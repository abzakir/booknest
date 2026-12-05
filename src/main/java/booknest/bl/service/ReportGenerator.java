package booknest.bl.service;

import booknest.bl.domain.AcquisitionOrder;
import booknest.bl.domain.Charge;
import booknest.bl.domain.ChargeType;
import booknest.bl.domain.ExportFormat;
import booknest.bl.domain.LibraryReport;
import booknest.bl.domain.Loan;
import booknest.bl.domain.Member;
import booknest.bl.domain.OrderLine;
import booknest.bl.domain.OrderStatus;
import booknest.bl.domain.Payment;
import booknest.bl.domain.PaymentMethod;
import booknest.bl.domain.PaymentStatus;
import booknest.bl.domain.ReportPeriod;
import booknest.bl.domain.ReportType;
import booknest.bl.domain.Title;
import booknest.bl.exception.DataAccessException;
import booknest.db.dao.ReportDAO;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Works out the figures of the seven UC-12 reports from loans, charges, orders, titles and members, in Java.
 * GRASP: Pure Fabrication, High Cohesion - only produces and exports reports.
 * GRASP: Creator - creates LibraryReport (SD-12 3.1.3).
 * GoF: Strategy - export(report, format) hands the report to a CsvReportExporter or PdfReportExporter.
 */
public class ReportGenerator {

    public static final String FILTER_CATEGORY = "category";
    public static final String FILTER_SUBJECT = "subject";
    public static final Path EXPORT_DIR = Path.of("exports");

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final int TOP = 15;
    /** Acquisition advice: a title lent this many times per copy in the period is busy. */
    public static final int BUSY_LOANS_PER_COPY = 3;
    public static final int MAX_EXTRA_COPIES = 5;

    /** The figures of one report before it becomes a LibraryReport. */
    private static final class Figures {
        private final List<String> columns = new ArrayList<>();
        private final List<List<String>> rows = new ArrayList<>();
        private final Map<String, Double> chart = new LinkedHashMap<>();
        private String total = "";
    }

    private final LoanRegister loans;
    private final AccountLedger ledger;
    private final AcquisitionRegister acquisitions;
    private final TitleCatalogue catalogue;
    private final ReservationQueue queue;
    private final MemberRegistry members;
    private final ReportDAO reportDAO;
    private final Map<ExportFormat, ReportExporter> exporters = new EnumMap<>(ExportFormat.class);

    public ReportGenerator(LoanRegister loans, AccountLedger ledger, AcquisitionRegister acquisitions,
                           TitleCatalogue catalogue, ReservationQueue queue, MemberRegistry members,
                           ReportDAO reportDAO) {
        this.loans = loans;
        this.ledger = ledger;
        this.acquisitions = acquisitions;
        this.catalogue = catalogue;
        this.queue = queue;
        this.members = members;
        this.reportDAO = reportDAO;
        addExporter(new CsvReportExporter());
        addExporter(new PdfReportExporter());
    }

    /** Another file format is one more ReportExporter (GRASP: Protected Variations). */
    public final void addExporter(ReportExporter exporter) {
        exporters.put(exporter.format(), exporter);
    }

    /** SD-12 2.1 count := countMatching(type, period, filters) */
    public int countMatching(ReportType type, ReportPeriod period, Map<String, String> filters) {
        return figures(type, period, filters, loans.loansIn(period), ledger.chargesIn(period)).rows.size();
    }

    /** Class diagram: + generate(type, period, filters) : LibraryReport. SD-12 3.1 */
    public LibraryReport generate(ReportType type, ReportPeriod period, Map<String, String> filters) {
        List<Loan> loanList = loans.loansIn(period);                       // SD-12 3.1.1
        List<Charge> chargeList = ledger.chargesIn(period);                // SD-12 3.1.2
        Figures f = figures(type, period, filters, loanList, chargeList);
        LibraryReport rep = new LibraryReport(type, period, describe(filters), Session.getStaff(),
                f.columns, f.rows, f.chart);                               // SD-12 3.1.3 create
        rep.setTotalLine(f.total);

        LocalDate earliest = loans.earliestLoanDate();                     // UC-12 extension 1a
        if (earliest != null && period.getFrom().isBefore(earliest)) {
            rep.markPartial("The library has data from " + DAY.format(earliest) + " only, so this report covers "
                    + period.startingFrom(earliest) + " (marked partial).");
        }
        if (rep.isEmpty()) {                                               // UC-12 extension 1b
            rep.setNote((rep.getNote().isEmpty() ? "" : rep.getNote() + " ")
                    + "No records match this period and these filters.");
        }
        if (Session.getStaff() != null) {
            reportDAO.insert(rep);                                         // UC-12 step 9
        }
        return rep;
    }

    /** Class diagram: + export(report) : Document. SD-12 4.1 - writes a CSV file. */
    public Document export(LibraryReport report) {
        return export(report, ExportFormat.CSV);
    }

    /**
     * Overload (compile-time polymorphism): export in a chosen format - the proposal asks for PDF and CSV.
     * GoF: Strategy - the format picks the exporter; render() is called polymorphically.
     */
    public Document export(LibraryReport report, ExportFormat format) {
        ReportExporter exporter = exporters.get(format);
        if (exporter == null) {
            throw new IllegalArgumentException("No exporter for " + format);
        }
        byte[] bytes = exporter.render(report);
        String fileName = "BookNest_" + report.getReportType().name() + "_" + report.getPeriodFrom() + "_"
                + report.getPeriodTo() + "." + format.getExtension();
        try {
            Files.createDirectories(EXPORT_DIR);
            Path file = EXPORT_DIR.resolve(fileName);
            Files.write(file, bytes);
            String content = format == ExportFormat.CSV ? new String(bytes, StandardCharsets.UTF_8)
                    : String.format("PDF document, %,d bytes", bytes.length);
            return new Document(fileName, file.toAbsolutePath().toString(), content);
        } catch (IOException e) {
            throw new DataAccessException("Could not save the report file (is it open in another program?): "
                    + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------ figures

    private Figures figures(ReportType type, ReportPeriod period, Map<String, String> filters,
                            List<Loan> loanList, List<Charge> chargeList) {
        List<Loan> matching = new ArrayList<>();
        for (Loan l : loanList) {
            if (matches(l.getMember(), l.getTitle().getSubject(), filters)) {
                matching.add(l);
            }
        }
        switch (type) {
            case CIRCULATION:
                return circulation(matching);
            case OVERDUE_LIST:
                return overdueList(matching, period, filters);
            case MOST_BORROWED:
                return mostBorrowed(matching);
            case FINE_COLLECTION:
                return fineCollection(chargeList, period, filters);
            case CATEGORY_DISTRIBUTION:
                return categoryDistribution(matching, filters);
            case ACQUISITION_ADVICE:
                return acquisitionAdvice(matching, filters);
            case SPENDING:
            default:
                return spending(period);
        }
    }

    private boolean matches(Member m, String subject, Map<String, String> filters) {
        String cat = filters.get(FILTER_CATEGORY);
        String subj = filters.get(FILTER_SUBJECT);
        if (cat != null && (m == null || m.getCategory() == null || !cat.equals(m.getCategory().getName()))) {
            return false;
        }
        return subj == null || subj.equals(subject);
    }

    /** Totals per subject - no member is named (UC-12 extension 1c). */
    private Figures circulation(List<Loan> list) {
        Figures f = new Figures();
        f.columns.addAll(List.of("Subject", "Loans issued", "Returned", "Still out", "Late"));
        Map<String, int[]> bySubject = new TreeMap<>();
        LocalDate today = LocalDate.now();
        for (Loan l : list) {
            int[] c = bySubject.computeIfAbsent(l.getTitle().getSubject(), k -> new int[4]);
            c[0]++;
            if (l.isActive()) c[2]++; else c[1]++;
            if (l.isOverdue(today)) c[3]++;
        }
        for (Map.Entry<String, int[]> e : bySubject.entrySet()) {
            int[] c = e.getValue();
            f.rows.add(List.of(e.getKey(), str(c[0]), str(c[1]), str(c[2]), str(c[3])));
            f.chart.put(e.getKey(), (double) c[0]);
        }
        f.total = "Total loans issued: " + list.size();
        return f;
    }

    /** The only report that names members (UC-12 extension 1c). */
    private Figures overdueList(List<Loan> issuedInPeriod, ReportPeriod period, Map<String, String> filters) {
        Figures f = new Figures();
        f.columns.addAll(List.of("Membership no", "Member", "Title", "Copy", "Due date", "Returned", "Days late"));
        LocalDate today = LocalDate.now();
        Map<Integer, Loan> late = new LinkedHashMap<>();
        for (Loan l : issuedInPeriod) {
            if (l.isOverdue(today)) {
                late.put(l.getLoanId(), l);
            }
        }
        // books still out and late whose due date falls in the period, even if issued earlier
        for (Loan l : loans.overdueLoans(today)) {
            if (period.contains(l.getDueDate()) && matches(l.getMember(), l.getTitle().getSubject(), filters)) {
                late.putIfAbsent(l.getLoanId(), l);
            }
        }
        List<Loan> sorted = new ArrayList<>(late.values());
        sorted.sort(Comparator.comparingInt((Loan l) -> l.daysLate(today)).reversed());
        for (Loan l : sorted) {
            f.rows.add(List.of(l.getMember().getMembershipNo(), l.getMember().getFullName(), l.getTitle().getName(),
                    l.getCopy().getAccessionNo(), DAY.format(l.getDueDate()),
                    l.getReturnedOn() == null ? "still out" : DAY.format(l.getReturnedOn()),
                    str(l.daysLate(today))));
            String cat = l.getMember().getCategory() == null ? "Other" : l.getMember().getCategory().getName();
            f.chart.merge(cat, 1.0, Double::sum);
        }
        f.total = sorted.size() + " overdue loan(s)";
        return f;
    }

    private Figures mostBorrowed(List<Loan> list) {
        Figures f = new Figures();
        f.columns.addAll(List.of("Rank", "Title", "Author", "Subject", "Times borrowed"));
        Map<Integer, Integer> counts = new HashMap<>();
        Map<Integer, Loan> sample = new HashMap<>();
        for (Loan l : list) {
            counts.merge(l.getTitle().getTitleId(), 1, Integer::sum);
            sample.putIfAbsent(l.getTitle().getTitleId(), l);
        }
        List<Integer> ids = new ArrayList<>(counts.keySet());
        ids.sort(Comparator.comparingInt((Integer id) -> counts.get(id)).reversed()
                .thenComparing(id -> sample.get(id).getTitle().getName()));
        int rank = 0;
        for (Integer id : ids) {
            if (rank == TOP) break;
            rank++;
            Loan l = sample.get(id);
            f.rows.add(List.of(str(rank), l.getTitle().getName(), l.getTitle().getAuthor(), l.getTitle().getSubject(),
                    str(counts.get(id))));
            if (rank <= 10) {
                f.chart.put(shorten(l.getTitle().getName()), (double) counts.get(id));
            }
        }
        f.total = list.size() + " loans of " + counts.size() + " different titles";
        return f;
    }

    /** Totals only (UC-12 extension 1c), matched against payments (Finance Office interest). */
    private Figures fineCollection(List<Charge> chargeList, ReportPeriod period, Map<String, String> filters) {
        Figures f = new Figures();
        f.columns.addAll(List.of("Item", "Count", "Amount (Rs)"));
        int[] n = new int[5];
        double[] amt = new double[5];
        for (Charge c : chargeList) {
            String subject = c.getLoan() == null ? null : c.getLoan().getTitle().getSubject();
            if (!matches(c.getMember(), subject == null ? filters.get(FILTER_SUBJECT) : subject, filters)) {
                continue;
            }
            int typeIdx = c.getChargeType() == ChargeType.OVERDUE ? 0 : 1;
            n[typeIdx]++;
            amt[typeIdx] += c.getAmount();
            int stateIdx = c.isWaived() ? 3 : c.isSettled() ? 2 : 4;
            n[stateIdx]++;
            amt[stateIdx] += c.getAmount();
        }
        String[] labels = {"Overdue fines raised", "Replacement charges raised", "Settled by payment",
                "Waived by administrator", "Still outstanding"};
        for (int i = 0; i < labels.length; i++) {
            if (n[i] > 0) {
                f.rows.add(List.of(labels[i], str(n[i]), money(amt[i])));
            }
        }
        Map<PaymentMethod, double[]> byMethod = new LinkedHashMap<>();
        double pendingAmt = 0;
        int pending = 0;
        double collected = 0;
        for (Payment p : ledger.paymentsIn(period)) {
            if (!matches(p.getMember(), filters.get(FILTER_SUBJECT), filters)) {
                continue;
            }
            if (p.getStatus() == PaymentStatus.APPROVED) {
                double[] v = byMethod.computeIfAbsent(p.getMethod(), k -> new double[2]);
                v[0]++;
                v[1] += p.getAmount();
                collected += p.getAmount();
            } else if (p.getStatus() == PaymentStatus.PENDING) {
                pending++;
                pendingAmt += p.getAmount();
            }
        }
        for (Map.Entry<PaymentMethod, double[]> e : byMethod.entrySet()) {
            f.rows.add(List.of("Payments received - " + e.getKey().getLabel(), str((int) e.getValue()[0]),
                    money(e.getValue()[1])));
        }
        if (pending > 0) {
            f.rows.add(List.of("Payments pending (no gateway reply)", str(pending), money(pendingAmt)));
        }
        f.chart.put("Fines raised", round(amt[0]));
        f.chart.put("Replacement raised", round(amt[1]));
        f.chart.put("Collected", round(collected));
        f.chart.put("Outstanding", round(amt[4]));
        f.total = "Collected in period: Rs " + money(collected);
        if (f.rows.isEmpty()) {
            f.chart.clear();
        }
        return f;
    }

    private Figures spending(ReportPeriod period) {
        Figures f = new Figures();
        f.columns.addAll(List.of("Order", "Supplier", "Placed on", "Status", "Copies ordered", "Copies received", "Value (Rs)"));
        double total = 0;
        for (AcquisitionOrder o : acquisitions.allOrders()) {
            if (o.getStatus() == OrderStatus.DRAFT || o.getStatus() == OrderStatus.CANCELLED
                    || !period.contains(o.getPlacedOn())) {
                continue;
            }
            int ordered = 0;
            int received = 0;
            for (OrderLine line : o.getLines()) {
                ordered += line.getCopiesOrdered();
                received += line.getCopiesReceived();
            }
            String supplier = o.getSupplier() == null ? "-" : o.getSupplier().getName();
            f.rows.add(List.of("#" + o.getOrderId(), supplier, DAY.format(o.getPlacedOn()), o.getStatus().name(),
                    str(ordered), str(received), money(o.totalCost())));
            f.chart.merge(supplier, round(o.totalCost()), Double::sum);
            total += o.totalCost();
        }
        f.total = "Total committed / spent: Rs " + money(total) + " of budget Rs " + money(acquisitions.budget());
        return f;
    }

    /** Proposal objective 7: category-wise distribution of members and loans (totals only, no names). */
    private Figures categoryDistribution(List<Loan> list, Map<String, String> filters) {
        Figures f = new Figures();
        f.columns.addAll(List.of("Member category", "Members", "Borrowed in period", "Loans", "Share of loans",
                "Loans per member", "Late now"));
        Map<String, Integer> memberCounts = members.countByCategory();
        Map<String, Integer> loanCounts = new LinkedHashMap<>();
        Map<String, Set<String>> borrowers = new HashMap<>();
        Map<String, Integer> late = new HashMap<>();
        LocalDate today = LocalDate.now();
        String only = filters.get(FILTER_CATEGORY);
        for (String cat : memberCounts.keySet()) {
            if (only == null || only.equals(cat)) {
                loanCounts.put(cat, 0);
            }
        }
        for (Loan l : list) {
            String cat = l.getMember().getCategory() == null ? "Other" : l.getMember().getCategory().getName();
            loanCounts.merge(cat, 1, Integer::sum);
            borrowers.computeIfAbsent(cat, k -> new HashSet<>()).add(l.getMember().getMembershipNo());
            if (l.isOverdue(today)) {
                late.merge(cat, 1, Integer::sum);
            }
        }
        int total = list.size();
        int people = 0;
        for (Map.Entry<String, Integer> e : loanCounts.entrySet()) {
            String cat = e.getKey();
            int n = e.getValue();
            int inCategory = memberCounts.getOrDefault(cat, 0);
            int active = borrowers.getOrDefault(cat, Set.of()).size();
            people += active;
            String share = total == 0 ? "0%" : Math.round(100.0 * n / total) + "%";
            String perMember = inCategory == 0 ? "-" : String.format("%.1f", (double) n / inCategory);
            f.rows.add(List.of(cat, str(inCategory), str(active), str(n), share, perMember,
                    str(late.getOrDefault(cat, 0))));
            if (n > 0) {
                f.chart.put(cat, (double) n);
            }
        }
        if (total == 0) {
            f.rows.clear();
        }
        f.total = total + " loans by " + people + " members in " + loanCounts.size() + " categories";
        return f;
    }

    /**
     * Proposal: "demand analysis that recommends addition of extra copies of highly borrowed books and
     * dead stock books". Busy = members waiting, or at least BUSY_LOANS_PER_COPY loans per copy in the
     * period. Dead stock = lendable title with copies but no loan in the period and nobody waiting.
     */
    private Figures acquisitionAdvice(List<Loan> list, Map<String, String> filters) {
        Figures f = new Figures();
        f.columns.addAll(List.of("Title", "Subject", "Copies", "Loans in period", "Waiting", "Loans per copy", "Advice"));
        Map<Integer, Integer> loanCounts = new HashMap<>();
        for (Loan l : list) {
            loanCounts.merge(l.getTitle().getTitleId(), 1, Integer::sum);
        }
        Map<Integer, Integer> waiting = queue.waitingCounts();
        String subject = filters.get(FILTER_SUBJECT);
        List<List<String>> buy = new ArrayList<>();
        List<Double> buyRank = new ArrayList<>();
        List<List<String>> dead = new ArrayList<>();
        int extraTotal = 0;
        for (Title t : catalogue.allTitles()) {
            if (subject != null && !subject.equals(t.getSubject())) {
                continue;
            }
            int held = t.copiesHeld();
            int n = loanCounts.getOrDefault(t.getTitleId(), 0);
            int w = waiting.getOrDefault(t.getTitleId(), 0);
            double perCopy = held == 0 ? n : (double) n / held;
            String ratio = String.format("%.1f", perCopy);
            if (w > 0 || (held > 0 && perCopy >= BUSY_LOANS_PER_COPY) || (held == 0 && n > 0)) {
                int wanted = (int) Math.ceil((n + 2.0 * w) / BUSY_LOANS_PER_COPY);
                int extra = Math.min(MAX_EXTRA_COPIES, Math.max(1, wanted - held));
                extraTotal += extra;
                buy.add(List.of(t.getName(), t.getSubject(), str(held), str(n), str(w), ratio,
                        (held == 0 ? "Replace - buy " + extra : "Buy " + extra + " more")
                                + (extra == 1 ? " copy" : " copies")));
                buyRank.add(perCopy + w);
            } else if (held > 0 && n == 0 && !t.isReferenceOnly()) {
                dead.add(List.of(t.getName(), t.getSubject(), str(held), "0", "0", "0.0",
                        held > 1 ? "Dead stock - keep 1, withdraw " + (held - 1) : "Dead stock - do not buy more"));
            }
        }
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < buy.size(); i++) {
            order.add(i);
        }
        order.sort(Comparator.comparingDouble((Integer i) -> buyRank.get(i)).reversed());
        for (Integer i : order) {
            f.rows.add(buy.get(i));
        }
        dead.sort(Comparator.comparing((List<String> r) -> r.get(0)));
        f.rows.addAll(dead);
        if (!f.rows.isEmpty()) {
            f.chart.put("Titles to buy more of", (double) buy.size());
            f.chart.put("Extra copies advised", (double) extraTotal);
            f.chart.put("Dead-stock titles", (double) dead.size());
        }
        f.total = buy.size() + " title(s) need " + extraTotal + " more copies; " + dead.size()
                + " title(s) are dead stock";
        return f;
    }

    // ------------------------------------------------------------------ helpers

    private static String describe(Map<String, String> filters) {
        List<String> parts = new ArrayList<>();
        if (filters.get(FILTER_CATEGORY) != null) parts.add("category = " + filters.get(FILTER_CATEGORY));
        if (filters.get(FILTER_SUBJECT) != null) parts.add("subject = " + filters.get(FILTER_SUBJECT));
        return String.join(", ", parts);
    }

    private static String str(int n) {
        return String.valueOf(n);
    }

    private static String money(double v) {
        return String.format("%,.2f", v);
    }

    private static double round(double v) {
        return Math.round(v * 100) / 100.0;
    }

    private static String shorten(String s) {
        return s.length() <= 22 ? s : s.substring(0, 21) + ".";
    }
}
