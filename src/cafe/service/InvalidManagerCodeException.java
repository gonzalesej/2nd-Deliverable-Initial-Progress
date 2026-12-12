package cafe.service;

// This error is thrown when the manager code that was typed for a refund is wrong.
// It is its own class so the screen can count the wrong tries and close after too many.
public class InvalidManagerCodeException extends IllegalArgumentException {

    // make the error with a message for the screen
    public InvalidManagerCodeException(String message) {
        super(message);
    }
}
