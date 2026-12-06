package exception;

public class ExpiredFoodException extends IllegalArgumentException {

    public ExpiredFoodException(String message) {
        super(message);
    }
}