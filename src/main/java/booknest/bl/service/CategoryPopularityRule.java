package booknest.bl.service;

import booknest.bl.domain.Title;

/**
 * "Category popularity of the members" (proposal objective 6): what members of the same membership
 * category (Undergraduate, Postgraduate, Faculty) borrowed in the last year.
 * Score = 2 points per loan. GoF: Strategy (one concrete RecommendationRule).
 */
public class CategoryPopularityRule implements RecommendationRule {

    public static final double POINTS_PER_LOAN = 2.0;

    @Override
    public double score(Title title, ReaderProfile profile) {
        return POINTS_PER_LOAN * profile.loansByCategory(title);
    }

    @Override
    public String reason(Title title, ReaderProfile profile) {
        int n = profile.loansByCategory(title);
        return "Borrowed " + n + (n == 1 ? " time" : " times") + " by " + profile.getCategoryName()
                + " members this year";
    }
}
