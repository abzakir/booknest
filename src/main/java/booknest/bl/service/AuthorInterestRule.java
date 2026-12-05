package booknest.bl.service;

import booknest.bl.domain.Title;

/**
 * More books by an author the member already chose: reserving Crime and Punishment suggests the rest of
 * Dostoevsky. Score = 4 points for every book the member borrowed or reserved by the title's author
 * (counted up to 3 books).
 * GoF: Strategy (one concrete RecommendationRule). Added without changing RecommendationEngine's ranking
 * code, which is the Protected Variations that RecommendationRule promises.
 */
public class AuthorInterestRule implements RecommendationRule {

    public static final double POINTS_PER_BOOK = 4.0;
    public static final int MAX_BOOKS_COUNTED = 3;

    @Override
    public double score(Title title, ReaderProfile profile) {
        int books = Math.min(profile.booksByAuthor(title.getAuthor()), MAX_BOOKS_COUNTED);
        return POINTS_PER_BOOK * books;
    }

    @Override
    public String reason(Title title, ReaderProfile profile) {
        int books = profile.booksByAuthor(title.getAuthor());
        return "You borrowed or reserved " + books + (books == 1 ? " book" : " books") + " by " + title.getAuthor();
    }

    @Override
    public boolean isPersonal() {
        return true;
    }
}
