package exception;

public class InvalidFoodException extends IllegalArgumentException {

    public InvalidFoodException(String message) {
        super(message);
    }
}