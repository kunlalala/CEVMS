package service;

import exception.AuthenticationException;
import exception.DataAccessException;
import exception.InvalidEventStateException;
import exception.ValidationException;
import java.util.ArrayList;
import java.util.List;
import model.AttendanceRecord;
import model.Event;
import model.Feedback;
import model.Registration;
import model.User;
import model.enums.AttendanceStatus;
import model.enums.Rating;
import model.enums.Role;
import repository.AttendanceRepository;
import repository.EventRepository;
import repository.FeedbackRepository;
import repository.RegistrationRepository;
import util.DateTimeUtil;
import util.SessionManager;
import util.Validator;

public class FeedbackService {
    private final FeedbackRepository feedbackRepository;
    private final RegistrationRepository registrationRepository;
    private final AttendanceRepository attendanceRepository;
    private final EventRepository eventRepository;

    public FeedbackService(
            FeedbackRepository feedbackRepository,
            RegistrationRepository registrationRepository,
            AttendanceRepository attendanceRepository,
            EventRepository eventRepository) {
        this.feedbackRepository = feedbackRepository;
        this.registrationRepository = registrationRepository;
        this.attendanceRepository = attendanceRepository;
        this.eventRepository = eventRepository;
    }

    public Feedback submitFeedback(String registrationId, Rating rating, String comment)
            throws AuthenticationException, ValidationException, InvalidEventStateException, DataAccessException {
        User current = SessionManager.requireRole(Role.PARTICIPANT);
        Registration reg = requireExistingRegistration(registrationId);

        if (!current.getId().equals(reg.getParticipantId())) {
            throw new AuthenticationException("You can only submit feedback for your own registrations.");
        }
        if (rating == null) {
            throw new ValidationException("Rating is required.");
        }

        List<AttendanceRecord> attendance = attendanceRepository.findByRegistrationId(reg.getId());
        if (attendance.isEmpty() || attendance.get(0).getStatus() != AttendanceStatus.PRESENT) {
            throw new InvalidEventStateException("Feedback can only be submitted after attending the event.");
        }

        if (feedbackRepository.findByRegistrationId(reg.getId()) != null) {
            throw new InvalidEventStateException("Feedback has already been submitted for this registration.");
        }

        String cleanComment = Validator.optionalText(comment, "Comment");
        Feedback feedback = new Feedback(
                feedbackRepository.nextId(),
                reg.getId(),
                rating,
                cleanComment,
                DateTimeUtil.today());
        feedbackRepository.add(feedback);
        return feedback;
    }

    public List<Feedback> getFeedbackForEvent(String eventId)
            throws AuthenticationException, ValidationException, DataAccessException {
        User current = SessionManager.requireLogin();
        Event event = requireExistingEvent(eventId);
        if (current.getRole() == Role.EVENT_ORGANISER && !current.getId().equals(event.getOrganiserId())) {
            throw new AuthenticationException("You can only view feedback for your own events.");
        }

        List<Registration> registrations = registrationRepository.findByEventId(event.getId());
        List<Feedback> result = new ArrayList<>();
        for (Registration reg : registrations) {
            Feedback feedback = feedbackRepository.findByRegistrationId(reg.getId());
            if (feedback != null) {
                result.add(feedback);
            }
        }
        return result;
    }

    public Feedback getByRegistrationId(String registrationId)
            throws AuthenticationException, ValidationException, DataAccessException {
        SessionManager.requireLogin();
        String cleanId = Validator.requireText(registrationId, "Registration ID");
        return feedbackRepository.findByRegistrationId(cleanId);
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
        Registration reg = registrationRepository.findById(cleanId);
        if (reg == null) {
            throw new ValidationException("Registration not found: " + cleanId);
        }
        return reg;
    }
}
