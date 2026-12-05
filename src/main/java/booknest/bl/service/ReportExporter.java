package booknest.bl.service;

import booknest.bl.domain.ExportFormat;
import booknest.bl.domain.LibraryReport;

/**
 * Turns a generated LibraryReport into the bytes of a file.
 * GoF: Strategy - ReportGenerator.export(report, format) picks CsvReportExporter or PdfReportExporter.
 * GRASP: Protected Variations - a new format (e.g. Excel) is one more class; ReportGenerator does not change.
 */
public interface ReportExporter {

    ExportFormat format();

    byte[] render(LibraryReport report);
}
