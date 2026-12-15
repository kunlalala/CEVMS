package exception;

/**
 * File read/write failure.
 */
public class DataAccessException extends CEVMSException {
    public DataAccessException(String message) {
        super(message);
    }
}
