package booknest.bl.service;

import booknest.bl.domain.Member;
import booknest.bl.domain.Recommendation;
import booknest.bl.domain.Reservation;
import booknest.bl.domain.Title;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Proposal objective 6: "a recommendation engine for members based on borrowing history and category
 * popularity". Rule-based on purpose (the proposal puts machine learning out of scope):
 *
 *   score(title) = 4 x books the member borrowed or reserved by that author   (AuthorInterestRule, up to 3)
 *                + 3 x books the member borrowed or reserved on that subject  (SubjectInterestRule, up to 4)
 *                + 2 x loans by members of the same category this year        (CategoryPopularityRule)
 *                + 1 x loans across the library this year                     (LibraryPopularityRule)
 *
 * A reservation counts as interest just like a loan, so reserving Crime and Punishment brings the rest of
 * Dostoevsky forward. Titles the member already borrowed, holds or reserved, reference-only titles and
 * titles with no copy are skipped.
 *
 * Order: titles with a personal reason (the author and subject rules) come before titles that are only
 * popular, so a member's own choices are never pushed out by what everybody borrows. Within that, the
 * highest personal score, then the highest total, then a copy on the shelf. A member with no loans or
 * reservations has no personal reasons and gets the popular titles (cold start).
 *
 * GRASP: Pure Fabrication, High Cohesion - only recommends. GRASP: Creator - creates Recommendation.
 * GoF: Strategy - the rules are interchangeable RecommendationRule objects.
 * Business rule in Java, data from the database through LoanRegister / TitleCatalogue (DAOs).
 */
public class RecommendationEngine {

    public static final int DEFAULT_COUNT = 6;
    public static final int POPULARITY_WINDOW_DAYS = 365;
    private static final int MAX_REASONS = 2;

    private record Part(double score, String reason) {
    }

    private record Pick(Recommendation recommendation, double personal) {
    }

    private final TitleCatalogue catalogue;
    private final LoanRegister loans;
    private final List<RecommendationRule> rules;

    public RecommendationEngine(TitleCatalogue catalogue, LoanRegister loans) {
        this(catalogue, loans, List.of(new AuthorInterestRule(), new SubjectInterestRule(),
                new CategoryPopularityRule(), new LibraryPopularityRule()));
    }

    public RecommendationEngine(TitleCatalogue catalogue, LoanRegister loans, List<RecommendationRule> rules) {
        this.catalogue = catalogue;
        this.loans = loans;
        this.rules = List.copyOf(rules);
    }

    public List<Recommendation> recommendFor(Member member) {
        return recommendFor(member, DEFAULT_COUNT);
    }

    /** Overload: how many suggestions to return. */
    public List<Recommendation> recommendFor(Member member, int howMany) {
        List<Title> all = catalogue.allTitles();
        return rank(all, profileOf(member, all), howMany);
    }

    /** Scores every title with every rule and keeps the best. Public so the unit tests can call it. */
    public List<Recommendation> rank(List<Title> titles, ReaderProfile profile, int howMany) {
        List<Pick> picks = new ArrayList<>();
        for (Title t : titles) {
            if (t.isReferenceOnly() || t.copiesHeld() == 0 || profile.alreadyHas(t)) {
                continue;
            }
            double total = 0;
            double personal = 0;
            List<Part> parts = new ArrayList<>();
            for (RecommendationRule rule : rules) {              // polymorphism: each rule scores its own way
                double s = rule.score(t, profile);
                if (s > 0) {
                    total += s;
                    if (rule.isPersonal()) {
                        personal += s;
                    }
                    parts.add(new Part(s, rule.reason(t, profile)));
                }
            }
            if (total > 0) {
                parts.sort(Comparator.comparingDouble(Part::score).reversed());
                List<String> reasons = new ArrayList<>();
                for (int i = 0; i < parts.size() && i < MAX_REASONS; i++) {
                    reasons.add(parts.get(i).reason());
                }
                picks.add(new Pick(new Recommendation(t, total, reasons), personal));  // GRASP: Creator
            }
        }
        picks.sort(Comparator.comparingDouble(Pick::personal).reversed()
                .thenComparing(Comparator.comparingDouble((Pick p) -> p.recommendation().getScore()).reversed())
                .thenComparing(p -> p.recommendation().isOnShelf() ? 0 : 1)
                .thenComparing(p -> p.recommendation().getTitle().getName()));
        int n = Math.max(1, howMany);
        List<Recommendation> best = new ArrayList<>();
        for (int i = 0; i < picks.size() && i < n; i++) {
            best.add(picks.get(i).recommendation());
        }
        return best;
    }

    /** Gathers what the rules need: the member's loans and reservations, and last year's popularity. */
    private ReaderProfile profileOf(Member member, List<Title> all) {
        Map<Integer, Title> byId = new HashMap<>();
        for (Title t : all) {
            byId.put(t.getTitleId(), t);
        }
        List<Title> borrowed = new ArrayList<>();
        for (Integer id : new HashSet<>(loans.titlesBorrowedBy(member))) {
            Title t = byId.get(id);
            if (t != null) {
                borrowed.add(t);
            }
        }
        List<Title> reserved = new ArrayList<>();
        for (Reservation r : member.getReservations()) {      // active ones: WAITING or READY
            reserved.add(byId.getOrDefault(r.getTitle().getTitleId(), r.getTitle()));
        }
        LocalDate since = LocalDate.now().minusDays(POPULARITY_WINDOW_DAYS);
        Map<Integer, Integer> byCategory = member.getCategory() == null ? Map.of()
                : loans.loanCountsForCategory(member.getCategory().getCategoryId(), since);
        String categoryName = member.getCategory() == null ? null : member.getCategory().getName();
        return profileFrom(categoryName, borrowed, reserved, byCategory, loans.loanCountsSince(since));
    }

    /**
     * Builds a ReaderProfile from the titles a member borrowed and reserved. Both count as interest in
     * the title's subject and author; a title borrowed and reserved again counts once.
     * Public static so the unit tests can call it without a database.
     */
    public static ReaderProfile profileFrom(String categoryName, Collection<Title> borrowed, Collection<Title> reserved,
                                            Map<Integer, Integer> categoryLoans, Map<Integer, Integer> libraryLoans) {
        Set<Integer> held = new HashSet<>();
        Map<String, Integer> perSubject = new HashMap<>();
        Map<String, Integer> perAuthor = new HashMap<>();
        List<Title> chosen = new ArrayList<>(borrowed);
        chosen.addAll(reserved);
        for (Title t : chosen) {
            if (!held.add(t.getTitleId())) {
                continue;
            }
            if (t.getSubject() != null) {
                perSubject.merge(t.getSubject(), 1, Integer::sum);
            }
            if (t.getAuthor() != null) {
                perAuthor.merge(t.getAuthor(), 1, Integer::sum);
            }
        }
        return new ReaderProfile(categoryName, held, perSubject, perAuthor, categoryLoans, libraryLoans);
    }
}
