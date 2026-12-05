package booknest.bl.exception;

/** A value typed by the user is missing or has the wrong format. */
public class ValidationException extends BookNestException {

    public ValidationException(String message) {
        super(message);
    }

    @Override
    public String getTitle() {
        return "Please check the input";
    }
}
