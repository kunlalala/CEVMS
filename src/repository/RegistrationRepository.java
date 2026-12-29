package repository;

import exception.DataAccessException;
import model.Registration;
import util.IdGenerator;

/**
 * Repository for Registration records (data/registrations.txt).
 */
public class RegistrationRepository extends FileRepository<Registration> {

    public RegistrationRepository() {
        super("registrations.txt", Registration::fromFileString, Registration::toFileString, Registration::getId);
    }

    public String nextId() throws DataAccessException {
        return nextId(IdGenerator.PREFIX_REGISTRATION);
    }
}
