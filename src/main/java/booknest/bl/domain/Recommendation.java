package booknest.bl.domain;

import java.util.List;

/**
 * One title the recommendation engine suggests to a member, with the reasons in plain words
 * (proposal objective 6). A value object: created by RecommendationEngine, never stored.
 */
public final class Recommendation {

    private final Title title;
    private final double score;
    private final List<String> reasons;

    public Recommendation(Title title, double score, List<String> reasons) {
        if (title == null) {
            throw new IllegalArgumentException("A recommendation needs a title.");
        }
        this.title = title;
        this.score = score;
        this.reasons = List.copyOf(reasons);
    }

    public Title getTitle() {
        return title;
    }

    public double getScore() {
        return score;
    }

    public List<String> getReasons() {
        return reasons;
    }

    /** All reasons on one line, strongest first. */
    public String getReason() {
        return String.join("  ·  ", reasons);
    }

    /** GRASP: Information Expert - asks the Title, which knows its copies. */
    public boolean isOnShelf() {
        return title.copiesFree() > 0;
    }

    @Override
    public String toString() {
        return title.getName() + " (" + String.format("%.0f", score) + ": " + getReason() + ")";
    }
}
