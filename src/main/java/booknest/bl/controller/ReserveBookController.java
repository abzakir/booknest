package booknest.bl.controller;

import booknest.bl.domain.BookCopy;
import booknest.bl.domain.Member;
import booknest.bl.domain.Reservation;
import booknest.bl.domain.ReservationStatus;
import booknest.bl.domain.Title;
import booknest.bl.exception.BusinessRuleException;
import booknest.bl.external.Notifier;
import booknest.bl.service.LibraryContext;
import booknest.bl.service.ReservationQueue;
import booknest.bl.service.TitleCatalogue;
import booknest.bl.service.TransactionScope;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * UC-3 Reserve Book (actor: Member). Follows SD-03.
 * GRASP: Controller. Low Coupling - the notifier is the Notifier interface, not a concrete class.
 */
public class ReserveBookController {

    /** Response of selectTitle: queueLength, earliestAvailability (SSD UC-3). */
    public record QueueInfo(Title title, int queueLength, LocalDate earliestAvailability, int copiesFree) {
    }

    private final TitleCatalogue catalogue;
    private final ReservationQueue queue;
    private final Notifier notifier;

    private Member member;
    private Title title;

    public ReserveBookController() {
        this(LibraryContext.get().catalogue(), LibraryContext.get().queue(), LibraryContext.get().notifier());
    }

    public ReserveBookController(TitleCatalogue catalogue, ReservationQueue queue, Notifier notifier) {
        this.catalogue = catalogue;
        this.queue = queue;
        this.notifier = notifier;
    }

    /** SSD event 1: selectTitle(titleId). SD-03 1.1 */
    public QueueInfo selectTitle(int titleId) throws BusinessRuleException {
        member = LibraryContext.get().currentMember();
        Title t = catalogue.findTitle(titleId);                     // SD-03 1.2
        int free = t.copiesFree();                                  // SD-03 1.3
        int length = queue.queueLengthFor(t);                       // SD-03 1.4
        LocalDate earliest = t.earliestReturnDate();                // SD-03 1.5

        if (!member.isActive()) {                                   // UC-3 step 2
            throw new BusinessRuleException(member.inactiveReason());
        }
        if (member.hasLoanOf(t)) {                                  // UC-3 ext 1a
            throw new BusinessRuleException("You already have \"" + t.getName()
                    + "\" on loan, so it cannot be reserved. Use Renew Loan to keep it longer.");
        }
        if (member.hasReservationFor(t)) {
            throw new BusinessRuleException("You are already in the queue for \"" + t.getName() + "\".");
        }
        if (member.reservationsLeft() <= 0) {                       // UC-3 ext 1b
            throw new BusinessRuleException("Reservation limit reached: your category allows "
                    + member.getCategory().getMaxReservations()
                    + " open reservations. Cancel one of your current reservations to reserve this book.");
        }
        if (t.copiesHeld() == 0) {
            throw new BusinessRuleException("The library has no copy of \"" + t.getName() + "\" in circulation.");
        }
        title = t;
        return new QueueInfo(t, length, earliest, free);
    }

    /** SSD event 2: confirmReservation(). Returns the reservation (queuePosition, lapseDate). SD-03 2.x */
    public Reservation confirmReservation() throws BusinessRuleException {
        if (title == null || member == null) {
            throw new BusinessRuleException("Select a title first.");
        }
        Reservation r;
        try (TransactionScope tx = TransactionScope.begin()) {
            r = queue.enqueue(member, title);                           // SD-03 2.1 (2.1.1 create)
            BookCopy free = firstFreeCopy(title);
            if (free != null) {                                         // opt [a copy is free now]
                free.markOnHold();
                catalogue.saveCopy(free);
                r.fulfil(free);                                         // SD-03 2.2
                queue.save(r);
            }
            tx.commit();
        }
        if (r.getStatus() == ReservationStatus.READY) {
            notifier.notifyCopyReady(member, r.getHoldExpiryDate());    // SD-03 2.3
        }
        title = null;
        return r;
    }

    private BookCopy firstFreeCopy(Title t) {
        for (BookCopy cp : t.getCopies()) {
            if (cp.isAvailable()) {
                return cp;
            }
        }
        return null;
    }

    /** UC-3 extension 1b: the member's current reservations. */
    public List<Reservation> myReservations() throws BusinessRuleException {
        return queue.reservationsFor(LibraryContext.get().currentMember());
    }

    /** UC-3 extension 1b step 2: cancel a waiting reservation (DELETE). */
    public void cancelReservation(int reservationId) throws BusinessRuleException {
        Member me = LibraryContext.get().currentMember();
        Reservation target = null;
        for (Reservation r : queue.reservationsFor(me)) {
            if (r.getReservationId() == reservationId) {
                target = r;
            }
        }
        if (target == null) {
            throw new BusinessRuleException("Reservation " + reservationId + " is not one of your open reservations.");
        }
        try (TransactionScope tx = TransactionScope.begin()) {
            if (target.getStatus() == ReservationStatus.READY && target.getHeldCopy() != null) {
                passOnOrRelease(target.getHeldCopy(), target.getTitle());
            }
            queue.cancel(target);
            tx.commit();
        }
    }

    /**
     * UC-3 extension 1c: holds not collected in time lapse, and the copy goes to the next
     * member in the queue (or back to the shelf). Run by the Librarian.
     */
    public List<Reservation> processExpiredHolds() {
        List<Reservation> lapsed = new ArrayList<>();
        for (Reservation r : queue.expiredHolds(LocalDate.now())) {
            try (TransactionScope tx = TransactionScope.begin()) {
                r.lapse();
                queue.save(r);
                if (r.getHeldCopy() != null) {
                    passOnOrRelease(r.getHeldCopy(), r.getTitle());
                }
                tx.commit();
            }
            lapsed.add(r);
        }
        return lapsed;
    }

    private void passOnOrRelease(BookCopy copy, Title t) {
        Reservation next = queue.nextFor(t);
        if (next != null) {
            queue.hold(next, copy);          // observers (notifier, dashboard) hear about it
        } else {
            copy.releaseHold();
            catalogue.saveCopy(copy);
        }
    }
}
