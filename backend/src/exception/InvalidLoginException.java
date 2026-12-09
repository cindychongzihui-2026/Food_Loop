package exception;

/** Indicates invalid login credentials. */
public class InvalidLoginException extends Exception {

    public InvalidLoginException(String message) {
        super(message);
    }
}