package exception;

/** Indicates insufficient available food stock. */
public class InsufficientStockException extends Exception {

    public InsufficientStockException(String message) {
        super(message);
    }
}