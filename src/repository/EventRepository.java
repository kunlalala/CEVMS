package repository;

import exception.DataAccessException;
import model.Event;
import util.IdGenerator;

/**
 * Repository for Event records (data/events.txt).
 */
public class EventRepository extends FileRepository<Event> {

    public EventRepository() {
        super("events.txt", Event::fromFileString, Event::toFileString, Event::getId);
    }

    public String nextId() throws DataAccessException {
        return nextId(IdGenerator.PREFIX_EVENT);
    }
}
