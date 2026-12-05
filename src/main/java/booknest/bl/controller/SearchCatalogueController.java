package booknest.bl.controller;

import booknest.bl.domain.SearchCriteria;
import booknest.bl.domain.Title;
import booknest.bl.exception.BusinessRuleException;
import booknest.bl.exception.ValidationException;
import booknest.bl.service.LibraryContext;
import booknest.bl.service.Session;
import booknest.bl.service.TitleCatalogue;

import java.time.LocalDate;
import java.util.List;

/**
 * UC-2 Search Catalogue (actor: Member; staff may search too). Follows SD-02.
 * GRASP: Controller.
 */
public class SearchCatalogueController {

    /** UC-2 extension 1b: more results than this is "too many". */
    public static final int TOO_MANY = 12;

    /** Response of selectTitle: titleRecord, copyStatuses, earliestReturnDate (SSD UC-2). */
    public record TitleRecord(Title title, LocalDate earliestReturnDate) {
    }

    private final TitleCatalogue catalogue;
    private SearchCriteria criteria;
    private List<Title> results = List.of();

    public SearchCatalogueController() {
        this(LibraryContext.get().catalogue());
    }

    public SearchCatalogueController(TitleCatalogue catalogue) {
        this.catalogue = catalogue;
    }

    /** SSD event 1: searchCatalogue(criteria). SD-02 1.1 */
    public List<Title> searchCatalogue(SearchCriteria criteria) throws ValidationException {
        validate(criteria);
        this.criteria = criteria;
        results = catalogue.search(criteria);                 // SD-02 1.2 (1.2.1 copiesHeld, 1.2.2 copiesFree per Title)
        catalogue.logSearch(Session.getMember(), criteria);   // SD-02 1.3 (1.3.1 create SearchRecord)
        return results;
    }

    /** SSD event 2: refineSearch(criteria) - narrow or re-order (loop in SD-02). */
    public List<Title> refineSearch(SearchCriteria refined) throws ValidationException {
        if (criteria == null) {
            throw new ValidationException("Search first, then refine the results.");
        }
        criteria = refined;
        results = catalogue.search(refined);
        return results;
    }

    /** SSD event 3: selectTitle(titleId). SD-02 3.x */
    public TitleRecord selectTitle(int titleId) throws BusinessRuleException {
        Title t = catalogue.findTitle(titleId);               // SD-02 3.1
        LocalDate earliest = t.earliestReturnDate();          // SD-02 3.2
        return new TitleRecord(t, earliest);
    }

    /** UC-2 extension 1a: no book matches - show the closest matches instead. */
    public List<Title> closestMatches() {
        return criteria == null ? List.of() : catalogue.closestMatches(criteria);
    }

    /** UC-2 extension 1b: too many books match. */
    public boolean tooManyResults() {
        return results.size() > TOO_MANY;
    }

    /** UC-2 extension 1a step 2: the member asks the library to buy the book (goes to acquisition). */
    public void requestPurchase(String whatToBuy) throws ValidationException {
        if (whatToBuy == null || whatToBuy.isBlank()) {
            throw new ValidationException("Say which book you want the library to buy.");
        }
        SearchCriteria request = new SearchCriteria("REQUEST: " + whatToBuy.trim());
        catalogue.search(request);
        catalogue.logSearch(Session.getMember(), request);
    }

    public List<String> subjects() {
        return catalogue.subjects();
    }

    private void validate(SearchCriteria c) throws ValidationException {
        if (c.getKeyword().isEmpty() && c.getSubject() == null) {
            throw new ValidationException("Type a title, author, subject, course code or ISBN to search.");
        }
        if (c.getKeyword().length() > 100) {
            throw new ValidationException("The search text is too long (100 characters at most).");
        }
        if (c.getField() == SearchCriteria.Field.ISBN && !c.getKeyword().matches("[0-9Xx -]+")) {
            throw new ValidationException("An ISBN contains only digits (and X for ISBN-10).");
        }
    }
}
