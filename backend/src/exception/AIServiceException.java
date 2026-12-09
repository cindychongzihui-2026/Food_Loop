package exception;

/** Represents failures during AI communication. */
public class AIServiceException extends Exception {
    public AIServiceException(String message) {
        super(message);
    }
}