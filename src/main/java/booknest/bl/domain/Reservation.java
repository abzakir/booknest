package booknest.bl.domain;

import java.time.LocalDate;
import java.util.Objects;

/**
 * A member's place in the queue for a title.
 * GRASP: Information Expert - the reservation changes its own state (fulfil, lapse).
 */
public class Reservation {

    /** Days a returned copy is kept for the member before the hold lapses. */
    public static final int HOLD_DAYS = 3;

    /** A waiting reservation stays in the queue for this many days. */
    public static final int VALID_DAYS = 60;

    private int reservationId;
    private final LocalDate placedOn;
    private int queuePosition;
    private ReservationStatus status;
    private LocalDate holdExpiryDate;

    private final Member member;     // places (1 member, 0..* reservations)
    private final Title title;       // for    (0..* reservations, 1 title)
    private BookCopy heldCopy;       // the copy kept for this member (when READY)

    /** SD-03 2.1.1 create(member, t, position). Called only from ReservationQueue.enqueue (Creator). */
    public Reservation(Member member, Title title, int queuePosition, LocalDate placedOn) {
        this(0, member, title, placedOn, queuePosition, ReservationStatus.WAITING, null, null);
    }

    /** Used by the DAO to rebuild a stored reservation. */
    public Reservation(int reservationId, Member member, Title title, LocalDate placedOn, int queuePosition,
                       ReservationStatus status, LocalDate holdExpiryDate, BookCopy heldCopy) {
        if (queuePosition < 1) {
            throw new IllegalArgumentException("Queue position starts at 1");
        }
        this.reservationId = reservationId;
        this.member = member;
        this.title = Objects.requireNonNull(title);
        this.placedOn = placedOn;
        this.queuePosition = queuePosition;
        this.status = status;
        this.holdExpiryDate = holdExpiryDate;
        this.heldCopy = heldCopy;
    }

    /** Class diagram: + isActive() : Boolean. Still waiting, or a copy is ready to collect. */
    public boolean isActive() {
        return status == ReservationStatus.WAITING || status == ReservationStatus.READY;
    }

    /** Class diagram: + fulfil(). SD-03 2.2: a copy is ready, so the hold period starts. */
    public void fulfil() {
        if (!isActive()) {
            throw new IllegalStateException("Reservation " + reservationId + " is " + status);
        }
        status = ReservationStatus.READY;
        holdExpiryDate = LocalDate.now().plusDays(HOLD_DAYS);
    }

    /** Overload of fulfil(): records which copy is being kept (UC-5 extension 1c). */
    public void fulfil(BookCopy copy) {
        this.heldCopy = Objects.requireNonNull(copy);
        fulfil();
    }

    /** Class diagram: + lapse(). UC-3 extension 1c: the member did not collect in time. */
    public void lapse() {
        status = ReservationStatus.LAPSED;
    }

    /** The member collected the held copy at the Issue counter. */
    public void collect() {
        if (status != ReservationStatus.READY) {
            throw new IllegalStateException("Reservation " + reservationId + " has no copy ready");
        }
        status = ReservationStatus.FULFILLED;
    }

    /** Someone ahead in the queue left, so this member moves up one place. */
    public void moveUp() {
        if (queuePosition > 1) {
            queuePosition--;
        }
    }

    /**
     * UC-3 step 6: the date the reservation will expire - the end of the hold when a copy
     * is ready, otherwise the end of the waiting period.
     */
    public LocalDate lapseDate() {
        if (status == ReservationStatus.READY && holdExpiryDate != null) {
            return holdExpiryDate;
        }
        return placedOn.plusDays(VALID_DAYS);
    }

    public boolean isHoldExpired(LocalDate today) {
        return status == ReservationStatus.READY && holdExpiryDate != null && holdExpiryDate.isBefore(today);
    }

    public int getReservationId() {
        return reservationId;
    }

    public void assignId(int reservationId) {
        if (this.reservationId != 0) {
            throw new IllegalStateException("Reservation already has id " + this.reservationId);
        }
        this.reservationId = reservationId;
    }

    public LocalDate getPlacedOn() {
        return placedOn;
    }

    public int getQueuePosition() {
        return queuePosition;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public LocalDate getHoldExpiryDate() {
        return holdExpiryDate;
    }

    public Member getMember() {
        return member;
    }

    public Title getTitle() {
        return title;
    }

    public BookCopy getHeldCopy() {
        return heldCopy;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Reservation other)) {
            return false;
        }
        return reservationId != 0 ? reservationId == other.reservationId : this == other;
    }

    @Override
    public int hashCode() {
        return reservationId != 0 ? Objects.hash(reservationId) : System.identityHashCode(this);
    }

    @Override
    public String toString() {
        return "Reservation " + reservationId + " for " + title.getName();
    }
}
