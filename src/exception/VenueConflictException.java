package exception;

/**
 * Overlapping venue booking.
 */
public class VenueConflictException extends CEVMSException {
    public VenueConflictException(String message) {
        super(message);
    }
}
