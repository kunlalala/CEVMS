package exception;

/**
 * Base checked exception for the system.
 */
public class CEVMSException extends Exception {
    public CEVMSException(String message) {
        super(message);
    }
}
