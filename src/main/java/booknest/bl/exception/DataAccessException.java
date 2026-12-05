package booknest.bl.exception;

/**
 * Thrown by every DAO when JDBC fails (wraps SQLException).
 * Unchecked, so persistence details never leak into controller signatures.
 */
public class DataAccessException extends RuntimeException {

    public static final String CANNOT_CONNECT =
            "Cannot connect to database. Check that MySQL is running and that db.properties is correct.";

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    public DataAccessException(String message) {
        super(message);
    }
}
