package exceptions;

public class InvalidOrderException extends ExchangeException {
    public InvalidOrderException(String message) {
        super(message);
    }
}
