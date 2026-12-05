package booknest.bl.service;

import booknest.bl.domain.Title;

import java.util.Map;
import java.util.Set;

/**
 * What the recommendation rules know about one reader: the titles they already have (borrowed or reserved),
 * how many of those books are on each subject and by each author, and what is popular in their membership
 * category and in the whole library over the last year. Built once by RecommendationEngine, then read by
 * every rule.
 * GRASP: Information Expert - each question a rule asks is answered here.
 */
public final class ReaderProfile {

    private final String categoryName;
    private final Set<Integer> titlesAlreadyHeld;
    private final Map<String, Integer> booksPerSubject;
    private final Map<String, Integer> booksPerAuthor;
    private final Map<Integer, Integer> categoryLoans;
    private final Map<Integer, Integer> libraryLoans;

    public ReaderProfile(String categoryName, Set<Integer> titlesAlreadyHeld, Map<String, Integer> booksPerSubject,
                         Map<String, Integer> booksPerAuthor, Map<Integer, Integer> categoryLoans,
                         Map<Integer, Integer> libraryLoans) {
        this.categoryName = categoryName == null ? "your category" : categoryName;
        this.titlesAlreadyHeld = Set.copyOf(titlesAlreadyHeld);
        this.booksPerSubject = Map.copyOf(booksPerSubject);
        this.booksPerAuthor = Map.copyOf(booksPerAuthor);
        this.categoryLoans = Map.copyOf(categoryLoans);
        this.libraryLoans = Map.copyOf(libraryLoans);
    }

    /** Overload without author history (no AuthorInterestRule points). */
    public ReaderProfile(String categoryName, Set<Integer> titlesAlreadyHeld, Map<String, Integer> booksPerSubject,
                         Map<Integer, Integer> categoryLoans, Map<Integer, Integer> libraryLoans) {
        this(categoryName, titlesAlreadyHeld, booksPerSubject, Map.of(), categoryLoans, libraryLoans);
    }

    /** The member borrowed this title before, has it now, or has reserved it. */
    public boolean alreadyHas(Title t) {
        return titlesAlreadyHeld.contains(t.getTitleId());
    }

    /** How many different books on this subject the member has borrowed or reserved. */
    public int booksOnSubject(String subject) {
        return subject == null ? 0 : booksPerSubject.getOrDefault(subject, 0);
    }

    /** How many different books by this author the member has borrowed or reserved. */
    public int booksByAuthor(String author) {
        return author == null ? 0 : booksPerAuthor.getOrDefault(author, 0);
    }

    /** Loans of this title in the last year by members of the same category (e.g. Undergraduate). */
    public int loansByCategory(Title t) {
        return categoryLoans.getOrDefault(t.getTitleId(), 0);
    }

    /** Loans of this title in the last year by anyone. */
    public int loansInLibrary(Title t) {
        return libraryLoans.getOrDefault(t.getTitleId(), 0);
    }

    public String getCategoryName() {
        return categoryName;
    }

    /** Nothing borrowed or reserved yet: only the popularity rules can say anything (cold start). */
    public boolean isNewReader() {
        return booksPerSubject.isEmpty() && booksPerAuthor.isEmpty();
    }
}
