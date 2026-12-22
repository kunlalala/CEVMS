package util;

import exception.AuthenticationException;
import model.User;
import model.enums.Role;

/**
 * Stores the currently logged-in user for the whole application.
 */
public final class SessionManager {

    private static User currentUser;

    private SessionManager() {
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static void setCurrentUser(User user) {
        currentUser = user;
    }

    public static void logout() {
        currentUser = null;
    }

    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    public static User requireLogin() throws AuthenticationException {
        if (currentUser == null) {
            throw new AuthenticationException("You must be logged in to do this.");
        }
        return currentUser;
    }

    public static User requireRole(Role... allowedRoles) throws AuthenticationException {
        User user = requireLogin();
        if (allowedRoles != null) {
            for (Role role : allowedRoles) {
                if (user.getRole() == role) {
                    return user;
                }
            }
        }
        throw new AuthenticationException("Access denied: your role (" + user.getRole() + ") is not allowed to do this.");
    }
}
