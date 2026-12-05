package booknest.bl.exception;

/**
 * Parent of the two checked exceptions a controller can throw.
 * The UI catches it and shows getMessage() to the user (never a stack trace).
 */
public abstract class BookNestException extends Exception {

    protected BookNestException(String message) {
        super(message);
    }

    /** Short heading the UI shows above the message. */
    public abstract String getTitle();
}
