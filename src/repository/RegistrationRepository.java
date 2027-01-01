package repository;

import java.util.List;

import exception.DataAccessException;
import model.Registration;
import util.IdGenerator;

public class RegistrationRepository extends FileRepository<Registration> {

    public RegistrationRepository() {
        super("registrations.txt", Registration::fromFileString, Registration::toFileString, Registration::getId);
    }

    public String nextId() throws DataAccessException {
        return nextId(IdGenerator.PREFIX_REGISTRATION);
    }

        public List<Registration> findByEventId(String eventId) throws DataAccessException {
        if (eventId == null || eventId.isBlank()) {
            return List.of();
        }
        return findBy(r -> eventId.equals(r.getEventId()));
    }
}
