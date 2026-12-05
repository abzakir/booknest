package booknest.bl.service;

import booknest.bl.domain.Title;

/**
 * One rule of the rule-based recommendation engine (proposal objective 6).
 * GoF: Strategy - every rule scores a title in its own way; the engine adds the scores up.
 * GRASP: Protected Variations - a new rule (or the machine-learning recommender the proposal lists as
 * future work) is one more class that implements this interface; RecommendationEngine does not change.
 */
public interface RecommendationRule {

    /** How strongly this rule suggests the title for this reader (0 = not at all). */
    double score(Title title, ReaderProfile profile);

    /** Why, in words the member understands. Only asked when score() is above 0. */
    String reason(Title title, ReaderProfile profile);

    /**
     * true when the rule scores from the member's own choices (their loans and reservations) rather than
     * from what other members borrow. The engine lists titles with a personal reason first.
     */
    default boolean isPersonal() {
        return false;
    }
}
