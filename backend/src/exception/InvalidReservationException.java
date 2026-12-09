package exception;

/** Indicates an invalid reservation operation. */
public class InvalidReservationException extends Exception {

    public InvalidReservationException(String message) {
        super(message);
    }
}