package booknest.bl.domain;

/**
 * changeType of UC-10 stateChange(changeType).
 * SD-10 alt fragments: Suspend or Reinstate, ExtendMembership, ChangeCategory.
 * The use case text adds "settle a disputed charge" (WaiveCharge) and UC-1 ext 1c needs
 * a way to clear a pending deposit (ConfirmDeposit).
 */
public enum AccountChange {
    SUSPEND("Suspend account"),
    REINSTATE("Reinstate account"),
    CONFIRM_DEPOSIT("Confirm deposit received"),
    EXTEND_MEMBERSHIP("Extend membership"),
    CHANGE_CATEGORY("Change category"),
    WAIVE_CHARGE("Waive a charge");

    private final String label;

    AccountChange(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
