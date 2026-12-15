package exception;

/**
 * Invalid login.
 */
public class AuthenticationException extends CEVMSException {
    public AuthenticationException(String message) {
        super(message);
    }
}
