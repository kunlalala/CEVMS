package repository;

import exception.DataAccessException;
import java.util.List;
import model.Feedback;
import util.IdGenerator;

public class FeedbackRepository extends FileRepository<Feedback> {

    public FeedbackRepository() {
        super("feedback.txt",
                Feedback::fromFileString,
                Feedback::toFileString,
                Feedback::getId);
    }

    public String nextId() throws DataAccessException {
        return nextId(IdGenerator.PREFIX_FEEDBACK);
    }

    public Feedback findByRegistrationId(String registrationId) throws DataAccessException {
        if (registrationId == null || registrationId.isBlank()) {
            return null;
        }
        List<Feedback> matches = findBy(f -> registrationId.equals(f.getRegistrationId()));
        return matches.isEmpty() ? null : matches.get(0);
    }
}
