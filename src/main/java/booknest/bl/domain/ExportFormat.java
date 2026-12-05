package booknest.bl.domain;

/** The file formats a report can be saved in (proposal objective 7: "Save reports as PDF and CSV files"). */
public enum ExportFormat {
    CSV("csv", "CSV spreadsheet"),
    PDF("pdf", "PDF document");

    private final String extension;
    private final String label;

    ExportFormat(String extension, String label) {
        this.extension = extension;
        this.label = label;
    }

    public String getExtension() {
        return extension;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
