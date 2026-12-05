package booknest.bl.service;

import booknest.bl.domain.Title;

/**
 * "Based on the borrowing record of a member and his/her interests in subjects" (proposal).
 * Score = 3 points for every book the member borrowed or reserved on the title's subject (counted up to
 * 4 books). A reservation shows interest as much as a loan does.
 * GoF: Strategy (one concrete RecommendationRule).
 */
public class SubjectInterestRule implements RecommendationRule {

    public static final double POINTS_PER_BOOK = 3.0;
    public static final int MAX_BOOKS_COUNTED = 4;

    @Override
    public double score(Title title, ReaderProfile profile) {
        int books = Math.min(profile.booksOnSubject(title.getSubject()), MAX_BOOKS_COUNTED);
        return POINTS_PER_BOOK * books;
    }

    @Override
    public String reason(Title title, ReaderProfile profile) {
        int books = profile.booksOnSubject(title.getSubject());
        return "You borrowed or reserved " + books + (books == 1 ? " book" : " books") + " on " + title.getSubject();
    }

    @Override
    public boolean isPersonal() {
        return true;
    }
}
