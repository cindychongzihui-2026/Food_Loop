package exception;

/** Indicates that a food listing has expired. */
public class ExpiredFoodException extends IllegalArgumentException {

    public ExpiredFoodException(String message) {
        super(message);
    }
}