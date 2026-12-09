package exception;

/** Indicates that a user account already exists. */
public class DuplicateUserException extends Exception {

    public DuplicateUserException(String message) {
        super(message);
    }
}
