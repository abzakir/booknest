package booknest.bl;

import booknest.bl.domain.BookCopy;
import booknest.bl.domain.CopyStatus;
import booknest.bl.domain.Librarian;
import booknest.bl.domain.LibraryReport;
import booknest.bl.domain.Recommendation;
import booknest.bl.domain.ReportPeriod;
import booknest.bl.domain.ReportType;
import booknest.bl.domain.Title;
import booknest.bl.service.AuthorInterestRule;
import booknest.bl.service.CsvReportExporter;
import booknest.bl.service.PdfReportExporter;
import booknest.bl.service.ReaderProfile;
import booknest.bl.service.RecommendationEngine;
import booknest.bl.service.SubjectInterestRule;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests of the recommendation engine (objective 6) and the PDF / CSV exporters (objective 7). */
class RecommendationAndExportTest {

    private static final LocalDate TODAY = LocalDate.now();

    private static Title title(int id, String name, String subject, boolean referenceOnly, CopyStatus... copies) {
        Title t = new Title(id, "97800000000" + id, name, "Author " + id, subject, "CS-" + id, 2020, 3000, referenceOnly);
        int n = 0;
        for (CopyStatus s : copies) {
            t.attachCopy(new BookCopy("ACC-" + id + "-" + (++n), t, "A1", s, "GOOD", TODAY.minusYears(1)));
        }
        return t;
    }

    private final Title patterns = title(1, "Head First Design Patterns", "Software Engineering", false, CopyStatus.AVAILABLE);
    private final Title larman = title(2, "Applying UML and Patterns", "Software Engineering", false, CopyStatus.ON_LOAN);
    private final Title clrs = title(3, "Introduction to Algorithms", "Algorithms", false, CopyStatus.AVAILABLE);
    private final Title calculus = title(4, "Thomas' Calculus", "Mathematics", false, CopyStatus.AVAILABLE);
    private final Title dictionary = title(5, "Oxford Dictionary", "Reference", true, CopyStatus.AVAILABLE);
    private final Title noCopies = title(6, "Withdrawn Book", "Software Engineering", false);
    private final List<Title> all = List.of(patterns, larman, clrs, calculus, dictionary, noCopies);

    private final RecommendationEngine engine = new RecommendationEngine(null, null);

    @Test
    void subjectHistoryOutranksPopularityAndSkipsWhatTheReaderHas() {
        // borrowed one SE book (title 7, not in the list) and already has larman
        ReaderProfile p = new ReaderProfile("Undergraduate", Set.of(2, 7), Map.of("Software Engineering", 2),
                Map.of(3, 1), Map.of(3, 2, 4, 1));
        List<Recommendation> recs = engine.rank(all, p, 6);

        assertEquals("Head First Design Patterns", recs.get(0).getTitle().getName());   // 3 x 2 = 6 points
        assertEquals(6.0, recs.get(0).getScore());
        assertEquals("Introduction to Algorithms", recs.get(1).getTitle().getName());   // 2 x 1 + 1 x 2 = 4
        assertEquals(4.0, recs.get(1).getScore());
        assertTrue(recs.get(1).getReason().startsWith("Borrowed 1 time by Undergraduate members"));
        assertEquals("Thomas' Calculus", recs.get(2).getTitle().getName());             // 1 x 1 = 1
        assertEquals(3, recs.size());   // larman (already has), dictionary (reference), no-copies title skipped
    }

    @Test
    void newReaderGetsPopularBooksOnly() {
        ReaderProfile p = new ReaderProfile("Faculty", Set.of(), Map.of(), Map.of(), Map.of(4, 3, 1, 1));
        assertTrue(p.isNewReader());
        List<Recommendation> recs = engine.rank(all, p, 6);
        assertEquals(List.of("Thomas' Calculus", "Head First Design Patterns"),
                recs.stream().map(r -> r.getTitle().getName()).toList());
    }

    @Test
    void subjectRuleCountsAtMostFourBooks() {
        ReaderProfile p = new ReaderProfile("Undergraduate", Set.of(), Map.of("Software Engineering", 9), Map.of(), Map.of());
        assertEquals(12.0, new SubjectInterestRule().score(patterns, p));
        assertEquals(1, engine.rank(all, p, 1).size());
    }

    private static Title book(int id, String name, String author, String subject) {
        Title t = new Title(id, "97800000000" + id, name, author, subject, null, 1866, 1500, false);
        t.attachCopy(new BookCopy("ACC-" + id + "-1", t, "LIT-D", CopyStatus.AVAILABLE, "GOOD", TODAY.minusYears(1)));
        return t;
    }

    private final Title crime = book(20, "Crime and Punishment", "Fyodor Dostoevsky", "Literature");
    private final Title idiot = book(21, "The Idiot", "Fyodor Dostoevsky", "Literature");
    private final Title trial = book(22, "The Trial", "Franz Kafka", "Literature");

    @Test
    void aReservationCountsAsInterest() {
        // no loans yet, one reservation: no longer a cold-start reader
        ReaderProfile p = RecommendationEngine.profileFrom("Undergraduate", List.of(), List.of(crime), Map.of(), Map.of());
        assertFalse(p.isNewReader());
        assertTrue(p.alreadyHas(crime));
        assertEquals(1, p.booksOnSubject("Literature"));
        assertEquals(1, p.booksByAuthor("Fyodor Dostoevsky"));
    }

    @Test
    void reservedBookBringsSameAuthorBeforePopularBooks() {
        // reserved Crime and Punishment; Calculus is very popular: 6 Undergraduate loans, 8 in the library
        ReaderProfile p = RecommendationEngine.profileFrom("Undergraduate", List.of(), List.of(crime),
                Map.of(4, 6), Map.of(4, 8));
        List<Recommendation> recs = engine.rank(List.of(crime, idiot, trial, calculus), p, 6);

        // personal reasons first: same author and subject (4 + 3), same subject (3); popular-only last (12 + 8)
        assertEquals(List.of("The Idiot", "The Trial", "Thomas' Calculus"),
                recs.stream().map(r -> r.getTitle().getName()).toList());
        assertEquals(7.0, recs.get(0).getScore());
        assertEquals(20.0, recs.get(2).getScore());
        assertTrue(recs.get(0).getReason().startsWith("You borrowed or reserved 1 book by Fyodor Dostoevsky"));
    }

    @Test
    void authorRuleCountsAtMostThreeBooks() {
        ReaderProfile p = new ReaderProfile("Undergraduate", Set.of(), Map.of(), Map.of("Author 3", 5), Map.of(), Map.of());
        assertEquals(12.0, new AuthorInterestRule().score(clrs, p));
        assertEquals(0.0, new AuthorInterestRule().score(patterns, p));
    }

    private LibraryReport report(int rows) {
        List<List<String>> data = new ArrayList<>();
        for (int i = 1; i <= rows; i++) {
            data.add(List.of(String.valueOf(i), "Title (" + i + ") – a long name that may need cutting to fit the column",
                    "Author, \"Quoted\"", String.valueOf(i * 2)));
        }
        LibraryReport r = new LibraryReport(ReportType.MOST_BORROWED, new ReportPeriod(TODAY.minusMonths(3), TODAY), "",
                new Librarian("LIB-01", "Ayesha Khan", "ayesha@booknest.edu.pk", "A"),
                List.of("Rank", "Title", "Author", "Times borrowed"), data, Map.of("Title 1", 9.0, "Title 2", 4.5));
        r.setTotalLine("Total: " + rows + " rows");
        return r;
    }

    @Test
    void pdfIsAValidMultiPageFile() {
        byte[] pdf = new PdfReportExporter().render(report(70));
        String text = new String(pdf, StandardCharsets.ISO_8859_1);
        assertTrue(text.startsWith("%PDF-1.4"));
        assertTrue(text.endsWith("%%EOF\n"));
        assertTrue(text.contains("/Count 3"), "70 rows should need 3 A4 landscape pages");
        assertTrue(text.contains("(Page 3 of 3) Tj"));
        assertTrue(text.contains("\\(1\\)"), "brackets in text must be escaped");
        assertFalse(text.contains("–"), "characters outside the PDF fonts are replaced");

        // every cross-reference offset must point at the start of its object
        int xref = Integer.parseInt(text.substring(text.lastIndexOf("startxref") + 10).trim().split("\\s+")[0]);
        String[] lines = text.substring(xref).split("\n");
        int objects = Integer.parseInt(lines[1].split(" ")[1]);
        for (int id = 1; id < objects; id++) {
            int offset = Integer.parseInt(lines[2 + id].substring(0, 10));
            assertTrue(text.startsWith(id + " 0 obj", offset), "object " + id + " offset");
        }
    }

    @Test
    void csvQuotesCommasAndQuotes() {
        String csv = new String(new CsvReportExporter().render(report(2)), StandardCharsets.UTF_8);
        assertTrue(csv.contains("\"Author, \"\"Quoted\"\"\""));
        assertTrue(csv.startsWith("BookNest - Most borrowed books"));
    }
}
