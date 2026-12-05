package exception;

public class ExpiredFoodException extends RuntimeException {

    public ExpiredFoodException(String message) {
        super(message);
    }    
}
