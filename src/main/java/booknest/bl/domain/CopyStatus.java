package booknest.bl.domain;

/** BOOK_COPY.status */
public enum CopyStatus {
    AVAILABLE, ON_LOAN, ON_HOLD, WITHDRAWN, LOST, DAMAGED;

    /** Copies that still belong to the shelf list (counted by Title.copiesHeld()). */
    public boolean isInCirculation() {
        return this == AVAILABLE || this == ON_LOAN || this == ON_HOLD;
    }
}
