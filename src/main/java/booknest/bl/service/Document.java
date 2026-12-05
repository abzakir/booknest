package booknest.bl.service;

/** The reportDocument returned by ReportGenerator.export(report) (SD-12 4.1): a saved CSV file. */
public final class Document {

    private final String fileName;
    private final String path;
    private final String content;

    public Document(String fileName, String path, String content) {
        this.fileName = fileName;
        this.path = path;
        this.content = content;
    }

    public String getFileName() {
        return fileName;
    }

    public String getPath() {
        return path;
    }

    public String getContent() {
        return content;
    }
}
