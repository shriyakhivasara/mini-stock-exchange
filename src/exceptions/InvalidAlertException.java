package exceptions;

/**
 * Thrown when a price alert makes no sense: a target of zero or less,
 * a condition that is already true right now, or the same alert twice.
 */
public class InvalidAlertException extends ExchangeException {

    public InvalidAlertException(String message) {
        super(message);
    }
}
