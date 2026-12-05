package booknest.bl.domain;

import java.time.LocalDate;
import java.util.Objects;

/** A report that a copy is lost or damaged, and its outcome (UC-8). */
public class LossDamageReport {

    private int reportId;
    private final LossKind kind;
    private final String damageDetails;
    private final LocalDate reportedOn;
    private boolean verified;

    private final Member member;    // files (1 member, 0..* reports)
    private final BookCopy copy;    // about (0..* reports, 1 copy)

    /** SD-08 2.1 create(member, cp, kind, details). */
    public LossDamageReport(Member member, BookCopy copy, LossKind kind, String damageDetails, LocalDate reportedOn) {
        this(0, member, copy, kind, damageDetails, reportedOn, false);
    }

    /** Used by the DAO to rebuild a stored report. */
    public LossDamageReport(int reportId, Member member, BookCopy copy, LossKind kind, String damageDetails,
                            LocalDate reportedOn, boolean verified) {
        this.reportId = reportId;
        this.member = member;
        this.copy = Objects.requireNonNull(copy);
        this.kind = Objects.requireNonNull(kind);
        this.damageDetails = damageDetails == null ? "" : damageDetails.trim();
        this.reportedOn = reportedOn;
        this.verified = verified;
    }

    /** Class diagram: + verify(). SD-08 4.1: the Librarian closes the case. */
    public void verify() {
        if (verified) {
            throw new IllegalStateException("Report " + reportId + " is already verified");
        }
        verified = true;
    }

    /** Class diagram: + isVerified() : Boolean */
    public boolean isVerified() {
        return verified;
    }

    public int getReportId() {
        return reportId;
    }

    public void assignId(int reportId) {
        if (this.reportId != 0) {
            throw new IllegalStateException("Report already has id " + this.reportId);
        }
        this.reportId = reportId;
    }

    public LossKind getKind() {
        return kind;
    }

    public String getDamageDetails() {
        return damageDetails;
    }

    public LocalDate getReportedOn() {
        return reportedOn;
    }

    public Member getMember() {
        return member;
    }

    public BookCopy getCopy() {
        return copy;
    }

    @Override
    public String toString() {
        return "Report " + reportId + " (" + kind + " " + copy.getAccessionNo() + ")";
    }
}
