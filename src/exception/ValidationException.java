package exception;

/**
 * Invalid user input.
 */
public class ValidationException extends CEVMSException {
    public ValidationException(String message) {
        super(message);
    }
}
