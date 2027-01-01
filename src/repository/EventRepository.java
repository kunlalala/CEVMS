package repository;

import exception.DataAccessException;
import model.Event;
import  model.enums.EventStatus;
import java.util.List;
import util.IdGenerator;

public class EventRepository extends FileRepository<Event> {
    public EventRepository() {
        super("events.txt", Event::fromFileString, Event::toFileString, Event::getId);
    }

    public String nextId()
        throws DataAccessException {
            return nextId(IdGenerator.PREFIX_EVENT);
        }

        public List<Event> findByOrganiserId(String organiserId) throws DataAccessException {
            if (organiserId == null || organiserId.isEmpty()) {
                return List.of();
            }
            return findBy(event -> organiserId.equals(event.getOrganiserId()));
        }

        public List<Event> findByStatus(EventStatus status) throws DataAccessException {
            if (status == null) {
                return List.of();
            }
            return findBy(event -> status == event.getStatus());
        }
}
