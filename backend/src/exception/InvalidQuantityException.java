package exception;

/** Indicates an invalid food quantity. */
public class InvalidQuantityException extends Exception {

    public InvalidQuantityException(String message) {
        super(message);
    }
}