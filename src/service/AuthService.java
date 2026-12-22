package service;

import exception.AuthenticationException;
import exception.DataAccessException;
import exception.ValidationException;
import model.Participant;
import model.User;
import repository.UserRepository;
import util.SessionManager;
import util.Validator;

/**
 * Login, participant self-registration and profile updates.
 */
public class AuthService {

    private final UserRepository userRepository;

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User login(String email, String password) throws AuthenticationException, DataAccessException {
        if (Validator.isBlank(email) || password == null || password.isEmpty()) {
            throw new AuthenticationException("Email and password are required.");
        }
        User user = userRepository.findByEmail(email.trim());
        if (user == null || user.getPassword() == null || !user.getPassword().equals(password)) {
            throw new AuthenticationException("Invalid email or password.");
        }
        SessionManager.setCurrentUser(user);
        return user;
    }

    public void logout() {
        SessionManager.logout();
    }

    /**
     * Self-registration is only for participants. Passwords are stored as plain text
     * in users.txt (the system does not use password hashing).
     */
    public User registerParticipant(String name, String email, String password, String phone)
            throws ValidationException, DataAccessException {
        String cleanName = Validator.requireText(name, "Name");
        String cleanEmail = Validator.requireEmail(email);
        String cleanPhone = Validator.requireText(phone, "Phone");
        if (password == null || password.isEmpty()) {
            throw new ValidationException("Password is required.");
        }
        if (userRepository.findByEmail(cleanEmail) != null) {
            throw new ValidationException("Email is already registered.");
        }

        String id = userRepository.nextId();
        Participant participant = new Participant(id, cleanName, cleanEmail, password, cleanPhone);
        userRepository.add(participant);
        return participant;
    }

    public User updateProfile(String userId, String name, String email, String phone)
            throws ValidationException, DataAccessException {
        String cleanName = Validator.requireText(name, "Name");
        String cleanEmail = Validator.requireEmail(email);
        String cleanPhone = Validator.requireText(phone, "Phone");

        User user = userRepository.findById(userId);
        if (user == null) {
            throw new ValidationException("User account not found.");
        }
        User existing = userRepository.findByEmail(cleanEmail);
        if (existing != null && !existing.getId().equals(userId)) {
            throw new ValidationException("Email is already used by another account.");
        }

        user.setName(cleanName);
        user.setEmail(cleanEmail);
        user.setPhone(cleanPhone);
        userRepository.update(user);

        User current = SessionManager.getCurrentUser();
        if (current != null && current.getId().equals(userId)) {
            SessionManager.setCurrentUser(user);
        }
        return user;
    }

    public void changePassword(String userId, String oldPassword, String newPassword)
            throws AuthenticationException, ValidationException, DataAccessException {
        User user = userRepository.findById(userId);
        if (user == null) {
            throw new AuthenticationException("User account not found.");
        }
        if (!oldPassword.equals(user.getPassword())) {
            throw new AuthenticationException("Current password is incorrect.");
        }
        if (newPassword == null || newPassword.isEmpty()) {
            throw new ValidationException("New password is required.");
        }
        user.setPassword(newPassword);
        userRepository.update(user);

        User current = SessionManager.getCurrentUser();
        if (current != null && current.getId().equals(userId)) {
            SessionManager.setCurrentUser(user);
        }
    }
}
