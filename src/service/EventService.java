package service;

import exception.AuthenticationException;
import exception.DataAccessException;
import exception.InvalidEventStateException;
import exception.ValidationException;
import model.Event;
import model.User;
import model.enums.EventStatus;
import model.enums.RegistrationOpen;
import model.enums.Role;
import repository.EventRepository;
import util.DateTimeUtil;
import util.SessionManager;
import util.Validator;
import java.util.List;
import java.time.LocalTime;
import java.time.LocalDate;

public class EventService {
    private final EventRepository eventRepository;

    public EventService(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    public List<Event> getMyEvents() throws AuthenticationException, DataAccessException {
        User current = SessionManager.requireRole(Role.EVENT_ORGANISER);
        return eventRepository.findByOrganiserId(current.getId());
    }

    public List<Event> getEventsByStatus(EventStatus status) throws DataAccessException {
        return eventRepository.findByStatus(status);
    }

    public Event createProposal(String title, String description, String categoryID, String date, String startTime,
            String endTime, double fee, int capacity, String remarks, boolean submit)
            throws AuthenticationException, ValidationException, DataAccessException {
        User current = SessionManager.requireRole(Role.EVENT_ORGANISER);
        EventStatus initialStatus = submit ? EventStatus.SUBMITTED : EventStatus.DRAFT;
        Event event = new Event(eventRepository.nextId(), null, null, null, null, null, null, 0.0, 0, current.getId(),
                initialStatus, null, RegistrationOpen.CLOSED);
        validateAndApply(event, title, description, categoryID, date, startTime, endTime, fee, capacity);
        eventRepository.add(event);
        return event;
    }

    public Event updateDraft(String eventId, String title, String description, String categoryID, String date,
            String startTime, String endTime, double fee, int capacity)
            throws AuthenticationException, ValidationException, InvalidEventStateException, DataAccessException {
        Event event = requireOwnedEvent(eventId);
        if (event.getStatus() != EventStatus.DRAFT) {
            throw new InvalidEventStateException("Only draft proposals can be updated.");
        }
        validateAndApply(event, title, description, categoryID, date, startTime, endTime, fee, capacity);
        eventRepository.update(event);
        return event;
    }

    public void submitDraft(String eventId)
            throws AuthenticationException, ValidationException, InvalidEventStateException, DataAccessException {
        Event event = requireOwnedEvent(eventId);
        if (event.getStatus() != EventStatus.DRAFT) {
            throw new InvalidEventStateException("Only draft proposals can be submitted.");
        }
        event.setStatus(EventStatus.SUBMITTED);
        eventRepository.update(event);
    }

    public void cancelEvent(String eventId, String reason)
            throws AuthenticationException, ValidationException, InvalidEventStateException, DataAccessException {
        Event event = requireOwnedEvent(eventId);
        if (event.getStatus() == EventStatus.CANCELLED || event.getStatus() == EventStatus.REJECTED) {
            throw new InvalidEventStateException("Event is already cancelled." + event.getStatus() + ".");
        }
        String cleanReason = Validator.requireText(reason, "Cancellation reason");
        event.setStatus(EventStatus.CANCELLED);
        event.setRegistrationOpen(RegistrationOpen.CLOSED);
        event.setRemarks(cleanReason);
        eventRepository.update(event);
    }

    public void setRegistrationOpen(String eventId, RegistrationOpen openState)
            throws AuthenticationException, ValidationException, InvalidEventStateException, DataAccessException {
        Event event = requireOwnedEvent(eventId);
        if (openState == null) {
            throw new InvalidEventStateException("Registration open state cannot be null.");
        }
        if (event.getStatus() != EventStatus.APPROVED) {
            throw new InvalidEventStateException("Only approved events can have registration opened or closed.");
        }
        if (DateTimeUtil.isPast(DateTimeUtil.formatDate(event.getDate()),
                DateTimeUtil.formatTime(event.getEndTime()))) {
            throw new InvalidEventStateException("Cannot change registration state for completed events.");
        }
        event.setRegistrationOpen(openState);
        eventRepository.update(event);
    }

    private Event requireOwnedEvent(String eventId)
            throws AuthenticationException, ValidationException, DataAccessException {
        User current = SessionManager.requireRole(Role.EVENT_ORGANISER);
        String cleanId = Validator.requireText(eventId, "Event ID");
        Event event = eventRepository.findById(cleanId);
        if (event == null) {
            throw new AuthenticationException("Event not found." + cleanId);
        }
        if (!current.getId().equals(event.getOrganiserId())) {
            throw new AuthenticationException("You do not have permission to modify this event.");
        }
        return event;
    }

    private void validateAndApply(Event event, String title, String description, String categoryID, String date,
            String startTime, String endTime, double fee, int capacity) throws ValidationException {
        String cleanTitle = Validator.requireText(title, "Title");
        String cleanDescription = Validator.requireText(description, "Description");
        String cleanCategory = Validator.requireText(categoryID, "Category ID");
        LocalDate parsedDate = DateTimeUtil.parseDate(date, "Date");
        LocalTime start = DateTimeUtil.parseTime(startTime, "Start Time");
        LocalTime end = DateTimeUtil.parseTime(endTime, "End Time");
        if (!end.isAfter(start)) {
            throw new ValidationException("End time must be after start time.");
        }
        String cleanDate = DateTimeUtil.formatDate(parsedDate);
        String cleanStart = DateTimeUtil.formatTime(start);
        String cleanEnd = DateTimeUtil.formatTime(end);
        if (DateTimeUtil.isPast(cleanDate, cleanStart)) {
            throw new ValidationException("Event date and time cannot be in the past.");
        }
        if (Double.isNaN(fee) || fee < 0) {
            throw new ValidationException("Fee must be a non-negative number.");
        }
        if (capacity <= 0) {
            throw new ValidationException("Capacity must be a positive integer.");
        }

        event.setTitle(cleanTitle);
        event.setDescription(cleanDescription);
        event.setCategoryId(cleanCategory);
        event.setDate(DateTimeUtil.parseDate(cleanDate));
        event.setStartTime(DateTimeUtil.parseTime(cleanStart));
        event.setEndTime(DateTimeUtil.parseTime(cleanEnd));
        event.setFee(fee);
        event.setCapacity(capacity);
    }
}
