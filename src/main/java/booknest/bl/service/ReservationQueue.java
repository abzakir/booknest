package booknest.bl.service;

import booknest.bl.domain.BookCopy;
import booknest.bl.domain.Member;
import booknest.bl.domain.Reservation;
import booknest.bl.domain.Title;
import booknest.db.dao.ReservationDAO;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The first-come-first-served queue of reservations per title.
 * GRASP: Pure Fabrication. GRASP: Creator - enqueue() creates the Reservation (SD-03 2.1.1).
 * GoF: Observer - this is the subject; observers hear about every copy held for a member.
 */
public class ReservationQueue {

    private final Map<Title, List<Reservation>> queues = new HashMap<>();
    private final List<ReservationObserver> observers = new CopyOnWriteArrayList<>();
    private final ReservationDAO reservationDAO;

    public ReservationQueue(ReservationDAO reservationDAO) {
        this.reservationDAO = reservationDAO;
    }

    // ------------------------------------------------------------------ Observer (subject side)

    public void addObserver(ReservationObserver observer) {
        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void removeObserver(ReservationObserver observer) {
        observers.remove(observer);
    }

    private void notifyObservers(Reservation r) {
        for (ReservationObserver o : observers) {
            try {
                o.copyHeld(r);
            } catch (RuntimeException e) {
                // one failing observer (e.g. a notifier that is down) must not undo the hold
            }
        }
    }

    // ------------------------------------------------------------------ class diagram operations

    /** Class diagram: + enqueue(member, title) : Reservation. SD-03 2.1, GRASP: Creator. */
    public Reservation enqueue(Member member, Title title) {
        int position = queueLengthFor(title) + 1;
        Reservation r = new Reservation(member, title, position, LocalDate.now());   // SD-03 2.1.1 create
        reservationDAO.insert(r);
        queues.computeIfAbsent(title, k -> new java.util.ArrayList<>()).add(r);
        return r;
    }

    /** Class diagram: + queueLengthFor(title) : Integer. Members still waiting. */
    public int queueLengthFor(Title title) {
        return reservationDAO.countWaiting(title);
    }

    /** Class diagram: + nextFor(title) : Reservation. SD-05 1.9. null when nobody waits. */
    public Reservation nextFor(Title title) {
        return reservationDAO.findNextWaiting(title);
    }

    // ------------------------------------------------------------------ queue upkeep

    /** SD-10 3.2 queued := reservationsFor(m) */
    public List<Reservation> reservationsFor(Member member) {
        List<Reservation> list = reservationDAO.findActiveByMember(member);
        member.setReservations(list);
        return list;
    }

    /** UC-5 extension 1c: keep the copy for this member and start the hold period. Notifies observers. */
    public void hold(Reservation r, BookCopy copy) {
        r.fulfil(copy);
        reservationDAO.update(r);
        notifyObservers(r);
    }

    public void save(Reservation r) {
        reservationDAO.update(r);
    }

    /** The READY reservation holding this copy, or null. */
    public Reservation heldFor(BookCopy copy) {
        return reservationDAO.findReadyByCopy(copy.getAccessionNo());
    }

    /** The member collected the held copy (UC-4). */
    public void collect(Reservation r) {
        r.collect();
        reservationDAO.update(r);
    }

    /** DELETE a waiting reservation; everyone behind it moves up one place. */
    public void cancel(Reservation r) {
        reservationDAO.delete(r.getReservationId());
        for (Reservation other : reservationDAO.findWaitingByTitle(r.getTitle())) {
            if (other.getQueuePosition() > r.getQueuePosition()) {
                other.moveUp();
                reservationDAO.update(other);
            }
        }
    }

    /** UC-3 extension 1c: holds that were not collected in time. */
    public List<Reservation> expiredHolds(LocalDate today) {
        return reservationDAO.findExpiredHolds(today);
    }

    public List<Reservation> allActive() {
        return reservationDAO.findAllActive();
    }

    public Map<Integer, Integer> waitingCounts() {
        return reservationDAO.countWaitingByTitle();
    }
}
