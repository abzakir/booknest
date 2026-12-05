package booknest.db.dao;

import booknest.bl.domain.Member;
import booknest.bl.domain.Reservation;
import booknest.bl.domain.Title;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Table RESERVATION. */
public interface ReservationDAO {

    void insert(Reservation reservation);

    void update(Reservation reservation);

    /** DELETE: a member cancels a reservation that is still waiting. */
    void delete(int reservationId);

    int countWaiting(Title title);

    /** First WAITING reservation in queue order, or null. */
    Reservation findNextWaiting(Title title);

    List<Reservation> findWaitingByTitle(Title title);

    List<Reservation> findActiveByMember(Member member);

    /** The READY reservation that is holding this copy, or null. */
    Reservation findReadyByCopy(String accessionNo);

    List<Reservation> findExpiredHolds(LocalDate today);

    List<Reservation> findAllActive();

    /** title_id -> members waiting. */
    Map<Integer, Integer> countWaitingByTitle();
}
