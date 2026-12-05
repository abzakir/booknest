package booknest.bl.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A produced report with its period and filters (UC-12). */
public class LibraryReport {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");

    private int reportId;
    private final ReportType reportType;
    private final LocalDate periodFrom;
    private final LocalDate periodTo;
    private final LocalDateTime generatedOn;
    private final String filters;
    private final Staff generatedBy;            // produces (1 administrator, 0..* reports)

    private final List<String> columns;
    private final List<List<String>> rows;
    private final Map<String, Double> chartData;
    private String totalLine = "";
    private String note = "";
    private boolean partial;

    /** SD-12 3.1.3 create(type, period, filters). Called only from ReportGenerator (Creator). */
    public LibraryReport(ReportType reportType, ReportPeriod period, String filters, Staff generatedBy,
                         List<String> columns, List<List<String>> rows, Map<String, Double> chartData) {
        this.reportType = reportType;
        this.periodFrom = period.getFrom();
        this.periodTo = period.getTo();
        this.filters = filters == null || filters.isBlank() ? "none" : filters;
        this.generatedBy = generatedBy;
        this.generatedOn = LocalDateTime.now();
        this.columns = new ArrayList<>(columns);
        this.rows = new ArrayList<>(rows);
        this.chartData = new LinkedHashMap<>(chartData);
    }

    /** Class diagram: + getSummary() : String. SD-12 3.2 */
    public String getSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append(reportType.getLabel()).append(" report for ")
          .append(new ReportPeriod(periodFrom, periodTo))
          .append(" | filters: ").append(filters)
          .append(" | ").append(rows.size()).append(rows.size() == 1 ? " row" : " rows");
        if (!totalLine.isEmpty()) {
            sb.append(" | ").append(totalLine);
        }
        if (partial) {
            sb.append(" | PARTIAL");
        }
        return sb.toString();
    }

    public String getGeneratedStamp() {
        return STAMP.format(generatedOn) + (generatedBy == null ? "" : " by " + generatedBy.getName());
    }

    public boolean isEmpty() {
        return rows.isEmpty();
    }

    public void markPartial(String why) {
        this.partial = true;
        this.note = why;
    }

    public void setTotalLine(String totalLine) {
        this.totalLine = totalLine == null ? "" : totalLine;
    }

    public void setNote(String note) {
        this.note = note == null ? "" : note;
    }

    public int getReportId() {
        return reportId;
    }

    public void assignId(int reportId) {
        this.reportId = reportId;
    }

    public ReportType getReportType() {
        return reportType;
    }

    public LocalDate getPeriodFrom() {
        return periodFrom;
    }

    public LocalDate getPeriodTo() {
        return periodTo;
    }

    public LocalDateTime getGeneratedOn() {
        return generatedOn;
    }

    public String getFilters() {
        return filters;
    }

    public Staff getGeneratedBy() {
        return generatedBy;
    }

    public List<String> getColumns() {
        return Collections.unmodifiableList(columns);
    }

    public List<List<String>> getRows() {
        return Collections.unmodifiableList(rows);
    }

    public Map<String, Double> getChartData() {
        return Collections.unmodifiableMap(chartData);
    }

    public String getTotalLine() {
        return totalLine;
    }

    public String getNote() {
        return note;
    }

    public boolean isPartial() {
        return partial;
    }
}
