package booknest.bl.service;

import booknest.bl.domain.ExportFormat;
import booknest.bl.domain.LibraryReport;
import booknest.bl.domain.ReportPeriod;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Saves a report as a PDF file (proposal objective 7: "Save reports as PDF and CSV files").
 * Plain Java with no extra library: it writes PDF 1.4 text, filled boxes and lines using the
 * built-in Helvetica fonts. A4 landscape; a bar chart of the report figures, then the table
 * (the header row repeats on every page), the total line and "Page x of y" footers.
 *
 * GoF: Strategy (one ReportExporter). GRASP: Pure Fabrication, High Cohesion - only draws the PDF.
 */
public class PdfReportExporter implements ReportExporter {

    private static final float PAGE_W = 842f;          // A4 landscape in points (1/72 inch)
    private static final float PAGE_H = 595f;
    private static final float MARGIN = 40f;
    private static final float BOTTOM = MARGIN + 24f;  // room left for the footer
    private static final float ROW_H = 17f;
    private static final float CELL_FONT = 9f;
    private static final int MAX_BARS = 10;

    private static final String TEAL = "0.05 0.45 0.42";
    private static final String DARK = "0.07 0.09 0.15";
    private static final String GREY = "0.40 0.43 0.48";
    private static final String AMBER = "0.60 0.36 0.02";
    private static final String STRIPE = "0.95 0.97 0.97";
    private static final String RULE = "0.80 0.83 0.86";
    private static final String WHITE = "1 1 1";
    private static final DateTimeFormatter PDF_DATE = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    /** The pages being drawn: each page is a PDF content stream (drawing commands). */
    private static final class Canvas {
        private final List<StringBuilder> pages = new ArrayList<>();
        private StringBuilder page;
        private float y;

        void newPage() {
            page = new StringBuilder();
            pages.add(page);
            y = PAGE_H - MARGIN;
        }

        void text(boolean bold, float size, float x, float atY, String s, String rgb) {
            page.append(rgb).append(" rg BT /").append(bold ? "F2" : "F1").append(' ').append(num(size))
                    .append(" Tf ").append(num(x)).append(' ').append(num(atY)).append(" Td (")
                    .append(escape(clean(s))).append(") Tj ET\n");
        }

        void box(String rgb, float x, float atY, float w, float h) {
            page.append(rgb).append(" rg ").append(num(x)).append(' ').append(num(atY)).append(' ')
                    .append(num(w)).append(' ').append(num(h)).append(" re f\n");
        }

        void line(float x1, float y1, float x2, float y2, float width, String rgb) {
            page.append(rgb).append(" RG ").append(num(width)).append(" w ").append(num(x1)).append(' ')
                    .append(num(y1)).append(" m ").append(num(x2)).append(' ').append(num(y2)).append(" l S\n");
        }
    }

    @Override
    public ExportFormat format() {
        return ExportFormat.PDF;
    }

    @Override
    public byte[] render(LibraryReport r) {
        Canvas c = new Canvas();
        c.newPage();
        float width = PAGE_W - 2 * MARGIN;

        c.box(TEAL, 0, PAGE_H - 10, PAGE_W, 10);
        c.text(true, 18, MARGIN, c.y - 12, "BookNest - " + r.getReportType().getLabel(), DARK);
        c.y -= 32;
        c.text(false, 10, MARGIN, c.y, "Period: " + new ReportPeriod(r.getPeriodFrom(), r.getPeriodTo()), GREY);
        c.y -= 14;
        c.text(false, 10, MARGIN, c.y, "Filters: " + (r.getFilters().isEmpty() ? "none" : r.getFilters()), GREY);
        c.y -= 14;
        c.text(false, 10, MARGIN, c.y, "Generated: " + r.getGeneratedStamp(), GREY);
        if (!r.getNote().isEmpty()) {
            for (String line : wrap(r.getNote(), width, 9)) {
                c.y -= 13;
                c.text(false, 9, MARGIN, c.y, line, AMBER);
            }
        }
        c.y -= 24;

        if (!r.getChartData().isEmpty()) {
            chart(c, r.getChartData(), width);
        }
        table(c, r.getColumns(), r.getRows(), width);
        if (!r.getTotalLine().isEmpty()) {
            if (c.y - 22 < BOTTOM) {
                c.newPage();
            }
            c.y -= 22;
            c.text(true, 11, MARGIN, c.y, r.getTotalLine(), DARK);
        }

        int n = c.pages.size();
        for (int i = 0; i < n; i++) {
            c.page = c.pages.get(i);
            c.line(MARGIN, MARGIN + 8, PAGE_W - MARGIN, MARGIN + 8, 0.5f, RULE);
            c.text(false, 8, MARGIN, MARGIN - 4,
                    "BookNest - Library Resource Management System  ·  CS-3004 Software Design & Analysis", GREY);
            String pg = "Page " + (i + 1) + " of " + n;
            c.text(false, 8, PAGE_W - MARGIN - width(pg, 8, false), MARGIN - 4, pg, GREY);
        }
        return assemble(c.pages, "BookNest - " + r.getReportType().getLabel());
    }

    // ------------------------------------------------------------------ drawing

    private void chart(Canvas c, Map<String, Double> data, float width) {
        List<Map.Entry<String, Double>> bars = new ArrayList<>(data.entrySet());
        if (bars.size() > MAX_BARS) {
            bars = bars.subList(0, MAX_BARS);
        }
        double max = 0;
        for (Map.Entry<String, Double> e : bars) {
            max = Math.max(max, e.getValue());
        }
        if (max <= 0) {
            return;
        }
        if (c.y - (20 + bars.size() * 15f) < BOTTOM) {
            c.newPage();
        }
        c.text(true, 11, MARGIN, c.y, "At a glance", DARK);
        c.y -= 6;
        float labelW = 180f;
        float barMax = Math.min(400f, width - labelW - 90f);
        for (Map.Entry<String, Double> e : bars) {
            c.y -= 15;
            c.text(false, 9, MARGIN, c.y + 2, fit(e.getKey(), labelW - 10, 9, false), DARK);
            float w = (float) (e.getValue() / max * barMax);
            c.box(TEAL, MARGIN + labelW, c.y, Math.max(w, 1.5f), 10);
            c.text(false, 9, MARGIN + labelW + w + 6, c.y + 2, number(e.getValue()), GREY);
        }
        c.y -= 24;
    }

    private void table(Canvas c, List<String> cols, List<List<String>> rows, float width) {
        if (cols.isEmpty()) {
            return;
        }
        float[] w = columnWidths(cols, rows, width);
        if (c.y - 3 * ROW_H < BOTTOM) {
            c.newPage();
        }
        headerRow(c, cols, w, width);
        if (rows.isEmpty()) {
            c.y -= ROW_H;
            c.text(false, CELL_FONT, MARGIN + 4, c.y + 5.5f, "No records match this period and these filters.", GREY);
        }
        int i = 0;
        for (List<String> row : rows) {
            if (c.y - ROW_H < BOTTOM) {
                c.newPage();
                headerRow(c, cols, w, width);
            }
            c.y -= ROW_H;
            if (i++ % 2 == 1) {
                c.box(STRIPE, MARGIN, c.y, width, ROW_H);
            }
            float x = MARGIN;
            for (int k = 0; k < cols.size(); k++) {
                String v = k < row.size() ? row.get(k) : "";
                c.text(false, CELL_FONT, x + 4, c.y + 5.5f, fit(v, w[k] - 8, CELL_FONT, false), DARK);
                x += w[k];
            }
        }
        c.line(MARGIN, c.y, MARGIN + width, c.y, 0.6f, RULE);
    }

    private void headerRow(Canvas c, List<String> cols, float[] w, float width) {
        c.y -= ROW_H + 2;
        c.box(TEAL, MARGIN, c.y, width, ROW_H + 2);
        float x = MARGIN;
        for (int k = 0; k < cols.size(); k++) {
            c.text(true, CELL_FONT, x + 4, c.y + 6.5f, fit(cols.get(k), w[k] - 8, CELL_FONT, true), WHITE);
            x += w[k];
        }
    }

    /** Each column gets room in proportion to its longest text (header + 2 at least, 45 at most). */
    private static float[] columnWidths(List<String> cols, List<List<String>> rows, float width) {
        float[] w = new float[cols.size()];
        float total = 0;
        for (int k = 0; k < cols.size(); k++) {
            int len = cols.get(k).length() + 2;          // bold header text is wider
            for (List<String> row : rows) {
                if (k < row.size() && row.get(k) != null) {
                    len = Math.max(len, row.get(k).length());
                }
            }
            w[k] = Math.min(Math.max(len, 5), 45);
            total += w[k];
        }
        for (int k = 0; k < w.length; k++) {
            w[k] = w[k] / total * width;
        }
        return w;
    }

    // ------------------------------------------------------------------ text helpers

    /** Approximate Helvetica widths (in ems) - enough to keep text inside its column. */
    private static float width(String s, float size, boolean bold) {
        float em = 0;
        for (char ch : clean(s).toCharArray()) {
            if ("iljtfrI.,;:!|' ".indexOf(ch) >= 0) {
                em += 0.30f;
            } else if ("mwMW@".indexOf(ch) >= 0) {
                em += 0.86f;
            } else if (Character.isUpperCase(ch)) {
                em += 0.69f;
            } else if (Character.isDigit(ch)) {
                em += 0.56f;
            } else {
                em += 0.54f;
            }
        }
        return em * size * (bold ? 1.06f : 1f);
    }

    /** Cuts the text with "..." when it is wider than the room it has. */
    private static String fit(String s, float room, float size, boolean bold) {
        String t = clean(s);
        if (width(t, size, bold) <= room) {
            return t;
        }
        while (!t.isEmpty() && width(t + "...", size, bold) > room) {
            t = t.substring(0, t.length() - 1);
        }
        return t.stripTrailing() + "...";
    }

    private static List<String> wrap(String text, float room, float size) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : clean(text).split(" ")) {
            String next = line.length() == 0 ? word : line + " " + word;
            if (width(next, size, false) > room && line.length() > 0) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(next);
            }
        }
        if (line.length() > 0) {
            lines.add(line.toString());
        }
        return lines;
    }

    /** Keeps only characters the built-in fonts can show (WinAnsi / Latin-1). */
    private static String clean(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder b = new StringBuilder(s.length());
        for (char ch : s.toCharArray()) {
            switch (ch) {
                case '–', '—', '−' -> b.append('-');
                case '‘', '’' -> b.append('\'');
                case '“', '”' -> b.append('"');
                case '…' -> b.append("...");
                case ' ', '\n', '\r', '\t' -> b.append(' ');
                default -> b.append(ch < 0x20 || (ch >= 0x7F && ch < 0xA0) || ch > 0xFF ? '?' : ch);
            }
        }
        return b.toString();
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

    private static String num(float v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }

    private static String number(double v) {
        return v == Math.rint(v) ? String.format(Locale.US, "%,.0f", v) : String.format(Locale.US, "%,.2f", v);
    }

    // ------------------------------------------------------------------ PDF file structure

    /**
     * Objects: 1 catalog, 2 page list, 3-4 fonts, then a page and its content stream per page, then the
     * document info. The cross-reference table lists the byte offset of every object.
     */
    private static byte[] assemble(List<StringBuilder> pages, String title) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int n = pages.size();
        int infoId = 5 + 2 * n;
        long[] offsets = new long[infoId + 1];

        write(out, "%PDF-1.4\n");
        out.write(new byte[]{'%', (byte) 0xE2, (byte) 0xE3, (byte) 0xCF, (byte) 0xD3, '\n'}, 0, 6);

        offsets[1] = out.size();
        write(out, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");
        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < n; i++) {
            kids.append(i == 0 ? "" : " ").append(5 + 2 * i).append(" 0 R");
        }
        offsets[2] = out.size();
        write(out, "2 0 obj\n<< /Type /Pages /Kids [" + kids + "] /Count " + n + " >>\nendobj\n");
        offsets[3] = out.size();
        write(out, "3 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>\nendobj\n");
        offsets[4] = out.size();
        write(out, "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>\nendobj\n");

        for (int i = 0; i < n; i++) {
            int pageId = 5 + 2 * i;
            int contentId = pageId + 1;
            offsets[pageId] = out.size();
            write(out, pageId + " 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + (int) PAGE_W + " " + (int) PAGE_H
                    + "] /Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents " + contentId + " 0 R >>\nendobj\n");
            byte[] body = pages.get(i).toString().getBytes(StandardCharsets.ISO_8859_1);
            offsets[contentId] = out.size();
            write(out, contentId + " 0 obj\n<< /Length " + body.length + " >>\nstream\n");
            out.write(body, 0, body.length);
            write(out, "\nendstream\nendobj\n");
        }

        offsets[infoId] = out.size();
        write(out, infoId + " 0 obj\n<< /Title (" + escape(clean(title)) + ") /Producer (BookNest) /CreationDate (D:"
                + LocalDateTime.now().format(PDF_DATE) + ") >>\nendobj\n");

        long xref = out.size();
        StringBuilder x = new StringBuilder("xref\n0 " + (infoId + 1) + "\n0000000000 65535 f \n");
        for (int id = 1; id <= infoId; id++) {
            x.append(String.format(Locale.ROOT, "%010d 00000 n \n", offsets[id]));
        }
        x.append("trailer\n<< /Size ").append(infoId + 1).append(" /Root 1 0 R /Info ").append(infoId)
                .append(" 0 R >>\nstartxref\n").append(xref).append("\n%%EOF\n");
        write(out, x.toString());
        return out.toByteArray();
    }

    private static void write(ByteArrayOutputStream out, String s) {
        byte[] b = s.getBytes(StandardCharsets.ISO_8859_1);
        out.write(b, 0, b.length);
    }
}
