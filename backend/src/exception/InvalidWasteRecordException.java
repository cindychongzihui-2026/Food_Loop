package exception;

/** Indicates invalid waste record information. */
public class InvalidWasteRecordException extends Exception {
    public InvalidWasteRecordException(String message) {
        super(message);
    }
}