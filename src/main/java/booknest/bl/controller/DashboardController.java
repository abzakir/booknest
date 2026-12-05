package booknest.bl.controller;

import booknest.bl.domain.Charge;
import booknest.bl.domain.CopyStatus;
import booknest.bl.domain.Loan;
import booknest.bl.domain.Member;
import booknest.bl.domain.Notification;
import booknest.bl.domain.Recommendation;
import booknest.bl.domain.Reservation;
import booknest.bl.domain.ReservationStatus;
import booknest.bl.exception.BusinessRuleException;
import booknest.bl.service.AuditTrail;
import booknest.bl.service.LibraryContext;
import booknest.bl.service.ReservationObserver;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Feeds the three role dashboards (not a use case). Also lets the dashboard's reservation
 * panel register as an Observer of the ReservationQueue (GoF Observer).
 */
public class DashboardController {

    /** Figures for the staff home page. */
    public record Stats(int titles, int copies, int onLoan, int overdue, int members, double outstanding,
                        int activeReservations, int readyHolds) {
    }

    /** Everything the member home page shows. */
    public record MemberSummary(Member member, List<Loan> loans, List<Charge> charges, List<Reservation> reservations,
                                List<Notification> notifications) {
    }

    private final LibraryContext ctx;

    public DashboardController() {
        this.ctx = LibraryContext.get();
    }

    public Stats libraryStats() {
        List<Reservation> active = ctx.queue().allActive();
        int ready = 0;
        for (Reservation r : active) {
            if (r.getStatus() == ReservationStatus.READY) ready++;
        }
        return new Stats(ctx.catalogue().countTitles(), ctx.catalogue().countCopies(),
                ctx.catalogue().countCopies(CopyStatus.ON_LOAN), ctx.loans().overdueLoans(LocalDate.now()).size(),
                ctx.members().count(), ctx.ledger().totalOutstanding(), active.size(), ready);
    }

    public List<Reservation> readyHolds() {
        List<Reservation> ready = new ArrayList<>();
        for (Reservation r : ctx.queue().allActive()) {
            if (r.getStatus() == ReservationStatus.READY) ready.add(r);
        }
        return ready;
    }

    public List<Reservation> activeReservations() {
        return ctx.queue().allActive();
    }

    public List<Loan> overdueLoans() {
        return ctx.loans().overdueLoans(LocalDate.now());
    }

    public List<AuditTrail.Entry> recentActivity(int limit) {
        return ctx.audit().recent(limit);
    }

    public MemberSummary memberSummary() throws BusinessRuleException {
        Member m = ctx.currentMember();
        List<Notification> inbox = ctx.daos().getNotificationDAO().findByMember(m.getMembershipNo(), 12);
        return new MemberSummary(m, m.getLoans(), m.getCharges(), m.getReservations(), inbox);
    }

    /** Proposal objective 6: "Recommended for you" on the member's home page (delegates only). */
    public List<Recommendation> recommendationsForMe() throws BusinessRuleException {
        return ctx.recommender().recommendFor(ctx.currentMember());
    }

    /** GoF Observer: the dashboard panel subscribes to "copy held" events. */
    public void addReservationObserver(ReservationObserver observer) {
        ctx.queue().addObserver(observer);
    }

    public void removeReservationObserver(ReservationObserver observer) {
        ctx.queue().removeObserver(observer);
    }

    public String fineRuleText() {
        return ctx.finePolicy().getStrategy().getDescription() + String.format(" at Rs %.2f", ctx.finePolicy().dailyRate());
    }
}
