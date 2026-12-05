package booknest.bl.domain;

/**
 * changeType of UC-9 stateChange(changeType, target).
 * SD-09 alt fragments: AddTitle, AddCopy, WithdrawCopy. The use case text adds
 * "correct details" and "move a copy"; DeleteCopy removes a copy that was never lent.
 */
public enum CatalogueChange {
    ADD_TITLE("Add title", false),
    EDIT_TITLE("Correct title details", false),
    ADD_COPY("Add copies", false),
    MOVE_COPY("Move a copy", true),
    WITHDRAW_COPY("Withdraw a copy", true),
    DELETE_COPY("Delete unused copy", true);

    private final String label;
    private final boolean targetsCopy;

    CatalogueChange(String label, boolean targetsCopy) {
        this.label = label;
        this.targetsCopy = targetsCopy;
    }

    public String getLabel() {
        return label;
    }

    /** true when the target is an accession number, false when it is a title id. */
    public boolean targetsCopy() {
        return targetsCopy;
    }

    @Override
    public String toString() {
        return label;
    }
}
