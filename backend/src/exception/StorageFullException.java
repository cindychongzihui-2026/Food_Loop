
package exception;

/** Indicates that fixed-size storage has reached capacity. */
public class StorageFullException extends Exception {

    public StorageFullException(String message) {
        super(message);
    }
}


