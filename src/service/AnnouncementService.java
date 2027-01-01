package service;

import exception.AuthenticationException;
import exception.DataAccessException;
import exception.ValidationException;
import model.Announcement;
import model.Event;
import model.User;
import model.enums.Role;
import repository.AnnouncementRepository;
import repository.EventRepository;
import util.DateTimeUtil;
import util.SessionManager;
import util.Validator;
import java.util.List;

public class AnnouncementService {
    private final AnnouncementRepository announcementRepository;
    private final EventRepository eventRepository;
    public AnnouncementService(AnnouncementRepository announcementRepository, EventRepository eventRepository) {
        this.announcementRepository = announcementRepository;
        this.eventRepository = eventRepository;
    }

    public List<Announcement> getAnnouncementsForEvent(String eventId) throws AuthenticationException, ValidationException, DataAccessException {
        User current = SessionManager.requireLogin();
        Event event = requireExistingEvent(eventId);
        if (current.getRole() == Role.EVENT_ORGANISER && !current.getId().equals(event.getOrganiserId())) {
            throw new AuthenticationException("You can onky view announcements for your own events");
        }
        return announcementRepository.findByEventId(event.getId());
    }

    public Announcement publishAnnouncement(String eventId, String title, String message) throws AuthenticationException, ValidationException, DataAccessException {
        User current = SessionManager.requireRole(Role.EVENT_ORGANISER);
        Event event = requireExistingEvent(eventId);
        if (!current.getId().equals(event.getOrganiserId())) {
            throw new AuthenticationException("You can only post announcements for own events.");
        }

        String cleanTitle = Validator.requireText(title, "Title");
        String cleanMessage = Validator.requireText(message, "message");
        Announcement announcement = new Announcement(announcementRepository.nextId(), event.getId(), cleanTitle, cleanMessage, DateTimeUtil.today());
        announcementRepository.add(announcement);
        return announcement;
    }

    private Event requireExistingEvent(String eventId) throws ValidationException, DataAccessException {
        String cleanId = Validator.requireText(eventId, "Event ID");
        Event event = eventRepository.findById(cleanId);
        if (event == null) {
            throw new ValidationException("Event not found: " + cleanId);
        }
        return event;
    }
}
