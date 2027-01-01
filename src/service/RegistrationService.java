package service;

import exception.AuthenticationException;
import exception.CapacityFullException;
import exception.DataAccessException;
import exception.DuplicateRegistrationException;
import exception.InvalidEventStateException;
import exception.ValidationException;
import java.time.LocalDate;
import java.util.List;
import model.Event;
import model.Policy;
import model.Registration;
import model.User;
import model.VenueBooking;
import model.enums.BookingStatus;
import model.enums.EventStatus;
import model.enums.RegistrationOpen;
import model.enums.RegistrationStatus;
import model.enums.Role;
import repository.EventRepository;
import repository.PolicyRepository;
import repository.RegistrationRepository;
import repository.VenueBookingRepository;
import util.DateTimeUtil;
import util.SessionManager;
import util.Validator;

public class RegistrationService {
    private static final String POLICY_REG_DEADLINE = "P001";
    private static final String POLICY_WITHDRAW_DEADLINE = "P002";
    private static final String POLICY_DEFAULT_CAPACITY = "P003";
    private final RegistrationRepository registrationRepository;
    private final EventRepository eventRepository;
    private final VenueBookingRepository venueBookingRepository;
    private final PolicyRepository policyRepository;

    public RegistrationService(
        RegistrationRepository registrationRepository,
        EventRepository eventRepository,
        VenueBookingRepository venueBookingRepository,
        PolicyRepository policyRepository) {
        this.registrationRepository = registrationRepository;
        this.eventRepository = eventRepository;
        this.venueBookingRepository = venueBookingRepository;
        this.policyRepository = policyRepository;
    }

    public Registration registerForEvent(String eventId) throws AuthenticationException, ValidationException, InvalidEventStateException, CapacityFullException, DuplicateRegistrationException, DataAccessException {
        User current = SessionManager.requireRole(Role.PARTICIPANT);
        Event event = requireExistingEvent(eventId);
        if (event.getStatus() != EventStatus.APPROVED) {
            throw new InvalidEventStateException("Registration is only allowed for APPROVED events.");
        }
        if (event.getRegistrationOpen() != RegistrationOpen.OPEN) {
            throw new InvalidEventStateException("Registration is currently CLOSED for this event.");
        }
        if (!hasConfirmedBooking(event.getId())) {
            throw new InvalidEventStateException("This event does not have a confirmed venue yet.");
        }
        int regDeadlineDays = getPolicyInt(POLICY_REG_DEADLINE);
        LocalDate today = DateTimeUtil.parseDate(DateTimeUtil.today());
        LocalDate regDeadline = event.getDate().minusDays(regDeadlineDays);
        if (!today.isBefore(regDeadline) && !today.isEqual(regDeadline)) {
            throw new InvalidEventStateException("Registration deadline has passed (" + DateTimeUtil.formatDate(regDeadline) + ").");
        }
        List<Registration> eventRegistrations = registrationRepository.findByEventId(event.getId());
        Registration existingForUser = null;
        int registeredCount = 0;
        for (Registration reg : eventRegistrations) {
            if (reg.getStatus() == RegistrationStatus.REGISTERED) {
                registeredCount++;
            }
            if (current.getId().equals(reg.getParticipantId())) {
                existingForUser = reg;
            }
        }
        if (existingForUser != null && existingForUser.getStatus() == RegistrationStatus.REGISTERED) {
            throw new DuplicateRegistrationException("You are already registered for this event.");
        }
        int capacity = event.getCapacity() > 0 ? event.getCapacity() : getPolicyInt(POLICY_DEFAULT_CAPACITY);
        if (registeredCount >= capacity) {
            throw new CapacityFullException("This event has reached full capacity (" + capacity + ").");
        }
        if (existingForUser != null) {
            existingForUser.setStatus(RegistrationStatus.REGISTERED);
            existingForUser.setRegDate(today);
            registrationRepository.update(existingForUser);
            return existingForUser;
        }
        Registration newReg = new Registration(
            registrationRepository.nextId(),
            event.getId(),
            current.getId(),
            today,
            RegistrationStatus.REGISTERED);
            registrationRepository.add(newReg);
            return newReg;
    }

    public Registration withdrawRegistration(String registrationId) throws AuthenticationException, ValidationException, InvalidEventStateException, DataAccessException {
        User current = SessionManager.requireRole(Role.PARTICIPANT);
        Registration reg = requireExistingRegistration(registrationId);
        if (!current.getId().equals(reg.getParticipantId())) {
            throw new AuthenticationException("You can only withdraw your own registrations.");
        }
        if (reg.getStatus() != RegistrationStatus.REGISTERED) {
            throw new InvalidEventStateException("This registration is already withdrawn.");
        }
        Event event = requireExistingEvent(reg.getEventId());
        int withdrawDeadlineDays = getPolicyInt(POLICY_WITHDRAW_DEADLINE);
        LocalDate today = DateTimeUtil.parseDate(DateTimeUtil.today());
        LocalDate withdrawDeadline = event.getDate().minusDays(withdrawDeadlineDays);
        if (today.isAfter(withdrawDeadline)) {
            throw new InvalidEventStateException("Withdrawal deadline has passed (" + DateTimeUtil.formatDate(withdrawDeadline) + ").");
        }
        reg.setStatus(RegistrationStatus.WITHDRAWN);
        registrationRepository.update(reg);
        return reg;
    }

    public List<Registration> getMyRegistrations() throws AuthenticationException, DataAccessException {
        User current = SessionManager.requireRole(Role.PARTICIPANT);
        return registrationRepository.findBy(r -> current.getId().equals(r.getParticipantId()));
    }

    public List<Registration> getRegistrationsForEvent(String eventId) throws AuthenticationException, ValidationException, DataAccessException {
        User current = SessionManager.requireLogin();
        Event event = requireExistingEvent(eventId);
        if (current.getRole() == Role.EVENT_ORGANISER && !current.getId().equals(event.getOrganiserId())) {
            throw new AuthenticationException("You can only view registrations for your own events.");
        } return registrationRepository.findByEventId(event.getId());
    }

    public int getRegisteredCount(String eventId) throws ValidationException, DataAccessException {
        Event event = requireExistingEvent(eventId);
        int count = 0;
        for (Registration reg : registrationRepository.findByEventId(event.getId())) {
            if (reg.getStatus() == RegistrationStatus.REGISTERED) {
                count++;
            }
        } return count;
    }

    private boolean hasConfirmedBooking(String eventId) throws DataAccessException {
        List<VenueBooking> bookings = venueBookingRepository.findBy(b -> eventId.equals(b.getEventId()) && b.getStatus() == BookingStatus.CONFIRMED);
        return !bookings.isEmpty();
    }

    private int getPolicyInt(String policyId) throws ValidationException, DataAccessException {
        Policy policy = policyRepository.findById(policyId);
        if (policy == null) {
            throw new ValidationException("Missing policy configuration: " + policyId);
        } return Validator.parseInt(policy.getValue(), policy.getKey());
    }

    private Event requireExistingEvent(String eventId) throws ValidationException, DataAccessException {
        String cleanId = Validator.requireText(eventId, "Event ID");
        Event event = eventRepository.findById(cleanId);
        if (event == null) {
            throw new ValidationException("Event not found: " + cleanId);
        } return event;
    }

    private Registration requireExistingRegistration(String registrationId) throws ValidationException, DataAccessException {
        String cleanId = Validator.requireText(registrationId, "Registration ID");
        Registration reg = registrationRepository.findById(cleanId);
        if (reg == null) {
            throw new ValidationException("Registration not found: " + cleanId);
        } return reg;
    }
}
