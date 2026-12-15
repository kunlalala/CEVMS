package exception;

/**
 * Action not allowed for the current event status.
 */
public class InvalidEventStateException extends CEVMSException {
    public InvalidEventStateException(String message) {
        super(message);
    }
}
