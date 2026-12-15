package exception;

/**
 * Event is full.
 */
public class CapacityFullException extends CEVMSException {
    public CapacityFullException(String message) {
        super(message);
    }
}
