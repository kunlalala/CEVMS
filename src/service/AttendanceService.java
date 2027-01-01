package service;

import exception.AuthenticationException;
import exception.DataAccessException;
import exception.InvalidEventStateException;
import exception.ValidationException;
import java.util.ArrayList;
import java.util.List;
import model.AttendanceRecord;
import model.Event;
import model.Registration;
import model.User;
import model.enums.AttendanceStatus;
import model.enums.RegistrationStatus;
import model.enums.Role;
import repository.AttendanceRepository;
import repository.EventRepository;
import repository.RegistrationRepository;
import util.DateTimeUtil;
import util.SessionManager;
import util.Validator;

public class AttendanceService {
    private final AttendanceRepository attendanceRepository;
    private final RegistrationRepository registrationRepository;
    private final EventRepository eventRepository;
    public AttendanceService(
        AttendanceRepository attendanceRepository,
        RegistrationRepository registrationRepository,
        EventRepository eventRepository) {
        this.attendanceRepository = attendanceRepository;
        this.registrationRepository = registrationRepository;
        this.eventRepository = eventRepository;
    }

    public List <AttendanceRecord> getAttendanceForEvent (String eventId) throws AuthenticationException, ValidationException, DataAccessException {
        User current = SessionManager.requireRole(Role.EVENT_ORGANISER);
        Event event = requireExistingEvent(eventId);
        if (!current.getId().equals(event.getOrganiserId())) {
            throw new AuthenticationException("You can only view attendance for your own events.");
        }

        List <Registration> registrations = registrationRepository.findByEventId(event.getId());
        List<AttendanceRecord> result = new ArrayList<>();
        for (Registration registration : registrations) {
            List<AttendanceRecord> matches = attendanceRepository.findByRegistrationId(registration.getId());
            if (!matches.isEmpty()) {
                result.add(matches.get(0));
            }
        } return result;
    }

        public AttendanceRecord recordAttendance(String registrationId, AttendanceStatus status)
            throws AuthenticationException, ValidationException, InvalidEventStateException, DataAccessException {
        User current = SessionManager.requireRole(Role.EVENT_ORGANISER);
        if (status == null) {
            throw new ValidationException("Attendance status is required.");
        }

        Registration registration = requireExistingRegistration(registrationId);
        Event event = requireExistingEvent(registration.getEventId());
        if (!current.getId().equals(event.getOrganiserId())) {
            throw new AuthenticationException("You can only record attendance for your own events.");
        }
        if (registration.getStatus() != RegistrationStatus.REGISTERED) {
            throw new InvalidEventStateException("Attendance can only be recorded for REGISTERED participants.");
        }

        String today = DateTimeUtil.today();
        List<AttendanceRecord> existing = attendanceRepository.findByRegistrationId(registration.getId());
        if (!existing.isEmpty()) {
            AttendanceRecord record = existing.get(0);
            record.setStatus(status);
            record.setRecordedDate(today);
            attendanceRepository.update(record);
            return record;
        }

        AttendanceRecord record = new AttendanceRecord(
                attendanceRepository.nextId(),
                registration.getId(),
                status,
                today);
        attendanceRepository.add(record);
        return record;
    }

    public AttendanceRecord getByRegistrationId(String registrationId)
            throws AuthenticationException, ValidationException, DataAccessException {
        SessionManager.requireLogin();
        String cleanId = Validator.requireText(registrationId, "Registration ID");
        List<AttendanceRecord> matches = attendanceRepository.findByRegistrationId(cleanId);
        return matches.isEmpty() ? null : matches.get(0);
    }

    public boolean isPresent(String registrationId) throws DataAccessException {
        List<AttendanceRecord> matches = attendanceRepository.findByRegistrationId(registrationId);
        return !matches.isEmpty() && matches.get(0).getStatus() == AttendanceStatus.PRESENT;
    }

    private Event requireExistingEvent(String eventId) throws ValidationException, DataAccessException {
        String cleanId = Validator.requireText(eventId, "Event ID");
        Event event = eventRepository.findById(cleanId);
        if (event == null) {
            throw new ValidationException("Event not found: " + cleanId);
        }
        return event;
    }

    private Registration requireExistingRegistration(String registrationId)
            throws ValidationException, DataAccessException {
        String cleanId = Validator.requireText(registrationId, "Registration ID");
        Registration registration = registrationRepository.findById(cleanId);
        if (registration == null) {
            throw new ValidationException("Registration not found: " + cleanId);
        }
        return registration;
    }
}
