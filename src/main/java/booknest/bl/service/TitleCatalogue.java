package booknest.bl.service;

import booknest.bl.domain.BookCopy;
import booknest.bl.domain.CopyStatus;
import booknest.bl.domain.LossDamageReport;
import booknest.bl.domain.LossKind;
import booknest.bl.domain.Member;
import booknest.bl.domain.SearchCriteria;
import booknest.bl.domain.SearchRecord;
import booknest.bl.domain.Title;
import booknest.bl.domain.TitleDetails;
import booknest.bl.exception.BusinessRuleException;
import booknest.db.dao.BookCopyDAO;
import booknest.db.dao.LossDamageReportDAO;
import booknest.db.dao.SearchRecordDAO;
import booknest.db.dao.TitleDAO;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The catalogue of titles and copies.
 * GRASP: Pure Fabrication. GRASP: Creator - logSearch() creates SearchRecord (SD-02 1.3.1)
 * and addTitle() creates Title (SD-09 3.1).
 * OOP: compile-time polymorphism - search(String) and search(SearchCriteria) are overloads.
 */
public class TitleCatalogue {

    private final Map<Integer, Title> titles = new LinkedHashMap<>();
    private final Map<String, BookCopy> copies = new HashMap<>();
    private int lastResultCount;

    private final TitleDAO titleDAO;
    private final BookCopyDAO bookCopyDAO;
    private final SearchRecordDAO searchRecordDAO;
    private final LossDamageReportDAO reportDAO;

    public TitleCatalogue(TitleDAO titleDAO, BookCopyDAO bookCopyDAO, SearchRecordDAO searchRecordDAO,
                          LossDamageReportDAO reportDAO) {
        this.titleDAO = titleDAO;
        this.bookCopyDAO = bookCopyDAO;
        this.searchRecordDAO = searchRecordDAO;
        this.reportDAO = reportDAO;
    }

    // ------------------------------------------------------------------ loss / damage reports (UC-8)

    /**
     * SD-08 2.1 create(member, cp, kind, details).
     * GRASP: Creator - the catalogue keeps the copies and records what happened to them.
     */
    public LossDamageReport newReport(Member member, BookCopy copy, LossKind kind, String details) {
        return new LossDamageReport(member, copy, kind, details, LocalDate.now());
    }

    public void recordReport(LossDamageReport report) {
        reportDAO.insert(report);
    }

    public void saveReport(LossDamageReport report) {
        reportDAO.update(report);
    }

    public LossDamageReport findReport(int reportId) throws BusinessRuleException {
        LossDamageReport r = reportDAO.findById(reportId);
        if (r == null) {
            throw new BusinessRuleException("There is no loss/damage report number " + reportId + ".");
        }
        return r;
    }

    public List<LossDamageReport> unverifiedReports() {
        return reportDAO.findUnverified();
    }

    /** Overload: a quick keyword search over every field. */
    public List<Title> search(String keyword) {
        return search(new SearchCriteria(keyword));
    }

    /** Class diagram: + search(criteria) : List&lt;Title&gt;. SD-02 1.2 */
    public List<Title> search(SearchCriteria criteria) {
        List<Title> found = new ArrayList<>();
        for (Title t : titleDAO.search(criteria)) {
            loadCopies(t);
            if (!criteria.isAvailableOnly() || t.copiesFree() > 0) {   // SD-02 1.2.2 copiesFree()
                found.add(t);
            }
        }
        if (criteria.getSort() == SearchCriteria.Sort.AVAILABILITY) {
            found.sort(Comparator.comparingInt(Title::copiesFree).reversed().thenComparing(Title::getName));
        }
        lastResultCount = found.size();
        return found;
    }

    /** UC-2 extension 1a: closest matches when nothing matches exactly. */
    public List<Title> closestMatches(SearchCriteria criteria) {
        List<Title> similar = criteria.getKeyword().isEmpty() ? List.of() : titleDAO.findSimilar(criteria.getKeyword());
        for (Title t : similar) {
            loadCopies(t);
        }
        return similar;
    }

    /** Class diagram: + findTitle(titleId) : Title. SD-02 3.1 / SD-03 1.2 / SD-09 1.2 */
    public Title findTitle(int titleId) throws BusinessRuleException {
        Title t = titleDAO.findById(titleId);
        if (t == null) {
            throw new BusinessRuleException("No title has the id " + titleId + ".");
        }
        loadCopies(t);
        return t;
    }

    /** Class diagram: + findCopy(accessionNo) : BookCopy. SD-04 2.1 / SD-05 1.2 / SD-08 1.2 */
    public BookCopy findCopy(String accessionNo) throws BusinessRuleException {
        BookCopy cp = bookCopyDAO.findByAccessionNo(accessionNo);
        if (cp == null) {
            throw new BusinessRuleException("No copy has the accession number " + accessionNo + ".");
        }
        copies.put(accessionNo, cp);
        return cp;
    }

    /**
     * Class diagram: + logSearch(member, criteria). SD-02 1.3.
     * GRASP: Creator + Information Expert - the catalogue ran the search, so it knows the result count.
     */
    public SearchRecord logSearch(Member member, SearchCriteria criteria) {
        SearchRecord record = new SearchRecord(member, criteria, lastResultCount);   // SD-02 1.3.1 create
        searchRecordDAO.insert(record);
        return record;
    }

    /** UC-9 extension 1a: the same book is already in the catalogue. */
    public Title findByIsbn(String isbn) {
        Title t = titleDAO.findByIsbn(isbn);
        if (t != null) {
            loadCopies(t);
        }
        return t;
    }

    /** SD-09 3.1 create(details). GRASP: Creator - the catalogue records titles. */
    public Title addTitle(TitleDetails details) {
        return new Title(details);
    }

    /** SD-09 3.4 save(t): INSERT a new title or UPDATE an existing one. */
    public void save(Title t) {
        if (t.getTitleId() == 0) {
            titleDAO.insert(t);
        } else {
            titleDAO.update(t);
        }
        titles.put(t.getTitleId(), t);
    }

    /** SD-09 3.2 / SD-11 4.3: assigns the next accession number; the Title creates the copy. */
    public BookCopy addCopy(Title t, String shelfLocation) {
        String accessionNo = bookCopyDAO.nextAccessionNo();
        BookCopy cp = t.addCopy(accessionNo, shelfLocation, LocalDate.now());
        bookCopyDAO.insert(cp);
        copies.put(accessionNo, cp);
        return cp;
    }

    public void saveCopy(BookCopy cp) {
        bookCopyDAO.update(cp);
        copies.put(cp.getAccessionNo(), cp);
    }

    /** DELETE: only for a copy that was never lent (the loan history must not be lost). */
    public void deleteCopy(BookCopy cp) {
        bookCopyDAO.delete(cp.getAccessionNo());
        copies.remove(cp.getAccessionNo());
    }

    public List<Title> allTitles() {
        List<Title> all = titleDAO.findAll();
        for (Title t : all) {
            loadCopies(t);
        }
        return all;
    }

    public List<String> subjects() {
        return titleDAO.findSubjects();
    }

    public int countTitles() {
        return titleDAO.countAll();
    }

    public int countCopies() {
        return bookCopyDAO.countAll();
    }

    public int countCopies(CopyStatus status) {
        return bookCopyDAO.countByStatus(status);
    }

    private void loadCopies(Title t) {
        for (BookCopy cp : bookCopyDAO.findByTitle(t)) {
            copies.put(cp.getAccessionNo(), cp);
        }
        titles.put(t.getTitleId(), t);
    }
}
