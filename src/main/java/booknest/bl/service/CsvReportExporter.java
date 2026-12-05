package booknest.bl.service;

import booknest.bl.domain.ExportFormat;
import booknest.bl.domain.LibraryReport;
import booknest.bl.domain.ReportPeriod;

import java.nio.charset.StandardCharsets;
import java.util.List;

/** The CSV file of SD-12 4.1 (opens in Excel). GoF: Strategy (one ReportExporter). */
public class CsvReportExporter implements ReportExporter {

    @Override
    public ExportFormat format() {
        return ExportFormat.CSV;
    }

    @Override
    public byte[] render(LibraryReport report) {
        StringBuilder sb = new StringBuilder();
        sb.append("BookNest - ").append(report.getReportType().getLabel()).append('\n');
        sb.append("Period,").append(csv(new ReportPeriod(report.getPeriodFrom(), report.getPeriodTo()).toString())).append('\n');
        sb.append("Filters,").append(csv(report.getFilters())).append('\n');
        sb.append("Generated,").append(csv(report.getGeneratedStamp())).append('\n');
        if (report.isPartial()) {
            sb.append("Note,").append(csv(report.getNote())).append('\n');
        }
        sb.append('\n');
        sb.append(String.join(",", report.getColumns().stream().map(CsvReportExporter::csv).toList())).append('\n');
        for (List<String> row : report.getRows()) {
            sb.append(String.join(",", row.stream().map(CsvReportExporter::csv).toList())).append('\n');
        }
        if (!report.getTotalLine().isEmpty()) {
            sb.append('\n').append(csv(report.getTotalLine())).append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String csv(String value) {
        String v = value == null ? "" : value;
        if (v.contains(",") || v.contains("\"") || v.contains("\n")) {
            return "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }
}
