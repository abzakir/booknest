package booknest.bl.exception;

/**
 * The input is well formed but a library rule refuses the action.
 * The message always names the rule that was broken (use case special requirement).
 */
public class BusinessRuleException extends BookNestException {

    public BusinessRuleException(String message) {
        super(message);
    }

    @Override
    public String getTitle() {
        return "Not allowed";
    }
}
