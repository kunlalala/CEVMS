package exception;

/**
 * Participant is already registered.
 */
public class DuplicateRegistrationException extends CEVMSException {
    public DuplicateRegistrationException(String message) {
        super(message);
    }
}
