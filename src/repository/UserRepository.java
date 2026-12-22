package repository;

import exception.DataAccessException;
import model.User;
import model.enums.Role;
import util.IdGenerator;

import java.util.ArrayList;
import java.util.List;

/**
 * Repository for User records (data/users.txt).
 */
public class UserRepository extends FileRepository<User> {

    public UserRepository() {
        super("users.txt", User::fromFileString, User::toFileString, User::getId);
    }

    public String nextId() throws DataAccessException {
        return nextId(IdGenerator.PREFIX_USER);
    }

    public User findByEmail(String email) throws DataAccessException {
        if (email == null) {
            return null;
        }
        String target = email.trim();
        for (User user : loadAll()) {
            if (user.getEmail() != null && user.getEmail().equalsIgnoreCase(target)) {
                return user;
            }
        }
        return null;
    }

    public List<User> findByRole(Role role) throws DataAccessException {
        List<User> users = new ArrayList<>();
        for (User user : loadAll()) {
            if (user.getRole() == role) {
                users.add(user);
            }
        }
        return users;
    }
}
