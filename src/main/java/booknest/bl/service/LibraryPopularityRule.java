package booknest.bl.service;

import booknest.bl.domain.Title;

/**
 * Popular across the whole library in the last year. Score = 1 point per loan.
 * Also the fallback for a new member with no history (cold start).
 * GoF: Strategy (one concrete RecommendationRule).
 */
public class LibraryPopularityRule implements RecommendationRule {

    public static final double POINTS_PER_LOAN = 1.0;

    @Override
    public double score(Title title, ReaderProfile profile) {
        return POINTS_PER_LOAN * profile.loansInLibrary(title);
    }

    @Override
    public String reason(Title title, ReaderProfile profile) {
        int n = profile.loansInLibrary(title);
        return "Borrowed " + n + (n == 1 ? " time" : " times") + " across the library this year";
    }
}
