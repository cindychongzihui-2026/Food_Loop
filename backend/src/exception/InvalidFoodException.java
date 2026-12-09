package exception;

/** Indicates invalid food information. */
public class InvalidFoodException extends IllegalArgumentException {

    public InvalidFoodException(String message) {
        super(message);
    }
}