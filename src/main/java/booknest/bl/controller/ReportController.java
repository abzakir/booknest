package booknest.bl.controller;

import booknest.bl.domain.ExportFormat;
import booknest.bl.domain.LibraryReport;
import booknest.bl.domain.MembershipCategory;
import booknest.bl.domain.ReportPeriod;
import booknest.bl.domain.ReportType;
import booknest.bl.exception.BusinessRuleException;
import booknest.bl.exception.ValidationException;
import booknest.bl.service.Document;
import booknest.bl.service.LibraryContext;
import booknest.bl.service.ReportGenerator;
import booknest.bl.service.Validator;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * UC-12 Generate Library Reports (actor: Library Administrator). Follows SD-12.
 * GRASP: Controller.
 */
public class ReportController {

    private final ReportGenerator generator;

    private ReportType reportType;
    private ReportPeriod period;
    private Map<String, String> filters = Map.of();
    private LibraryReport report;

    public ReportController() {
        this(LibraryContext.get().reports());
    }

    public ReportController(ReportGenerator generator) {
        this.generator = generator;
    }

    /** SSD event 1: selectReport(reportType). SD-12 1.1 */
    public void selectReport(ReportType type) throws ValidationException {
        if (type == null) {
            throw new ValidationException("Choose a report.");
        }
        this.reportType = type;
        this.report = null;
    }

    /** SSD event 2: statePeriodAndFilters(from, to, filters). Returns recordCount. SD-12 2.x */
    public int statePeriodAndFilters(LocalDate from, LocalDate to, Map<String, String> chosenFilters)
            throws ValidationException, BusinessRuleException {
        if (reportType == null) {
            throw new BusinessRuleException("Choose the report first.");
        }
        Validator.period(from, to);
        period = new ReportPeriod(from, to);
        Map<String, String> clean = new HashMap<>();
        if (chosenFilters != null) {
            chosenFilters.forEach((k, v) -> {
                if (v != null && !v.isBlank()) {
                    clean.put(k, v);
                }
            });
        }
        filters = clean;
        report = null;
        return generator.countMatching(reportType, period, filters);       // SD-12 2.1
    }

    /** SSD event 3: confirmRequest(). Returns report, period, filters, generatedOn. SD-12 3.x */
    public LibraryReport confirmRequest() throws BusinessRuleException {
        if (period == null) {
            throw new BusinessRuleException("State the period first.");
        }
        report = generator.generate(reportType, period, filters);          // SD-12 3.1 (3.1.1-3.1.3)
        report.getSummary();                                               // SD-12 3.2
        return report;
    }

    /** SSD event 4: requestExport(). Returns the reportDocument (a CSV file). SD-12 4.x */
    public Document requestExport() throws BusinessRuleException {
        if (report == null) {
            throw new BusinessRuleException("Generate the report first.");
        }
        return generator.export(report);                                   // SD-12 4.1
    }

    /** requestExport() with a chosen format: PDF or CSV (proposal objective 7). SD-12 4.1 */
    public Document requestExport(ExportFormat format) throws BusinessRuleException {
        if (report == null) {
            throw new BusinessRuleException("Generate the report first.");
        }
        if (format == null) {
            throw new BusinessRuleException("Choose PDF or CSV.");
        }
        return generator.export(report, format);                           // SD-12 4.1
    }

    public List<String> categoryNames() {
        List<String> names = new ArrayList<>();
        for (MembershipCategory c : LibraryContext.get().members().getCategories()) {
            names.add(c.getName());
        }
        return names;
    }

    public List<String> subjects() {
        return LibraryContext.get().catalogue().subjects();
    }
}
