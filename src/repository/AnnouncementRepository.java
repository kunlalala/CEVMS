package repository;

import model.Announcement;
import exception.DataAccessException;
import util.IdGenerator;
import java.util.List;

public class AnnouncementRepository extends FileRepository<Announcement> {
    public AnnouncementRepository() {
        super("announcements.txt", 
        Announcement::fromFileString, 
        Announcement::toFileString, 
        Announcement::getId
        );
    }

    public String nextId() throws DataAccessException {
        return nextId(IdGenerator.PREFIX_ANNOUNCEMENT);
    }

    public List<Announcement> findByEventId(String eventId) throws DataAccessException {
        if (eventId == null || eventId.isBlank()) {
            return List.of();
        }
        return findBy(announcement -> eventId.equals(announcement.getEventId()));
    }
}
