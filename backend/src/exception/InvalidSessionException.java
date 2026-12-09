package exception;

/** Indicates an invalid authentication session. */
public class InvalidSessionException extends Exception {

    public InvalidSessionException(String message) {
        super(message);
    }
}
