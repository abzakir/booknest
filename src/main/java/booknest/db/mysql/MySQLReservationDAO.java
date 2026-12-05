package booknest.db.mysql;

import booknest.bl.domain.BookCopy;
import booknest.bl.domain.Member;
import booknest.bl.domain.Reservation;
import booknest.bl.domain.ReservationStatus;
import booknest.bl.domain.Title;
import booknest.db.dao.ReservationDAO;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** JDBC implementation of ReservationDAO (table RESERVATION). */
public class MySQLReservationDAO extends MySQLBaseDAO implements ReservationDAO {

    private static final String SELECT =
            "SELECT r.reservation_id, r.placed_on, r.queue_position, r.status AS r_status, r.hold_expiry_date, "
          + Rows.MEMBER_COLS + ", " + Rows.TITLE_COLS + ", " + Rows.COPY_COLS
          + " FROM RESERVATION r"
          + " JOIN MEMBER m ON m.membership_no = r.membership_no" + Rows.MEMBER_JOIN
          + " JOIN TITLE t ON t.title_id = r.title_id"
          + " LEFT JOIN BOOK_COPY bc ON bc.accession_no = r.held_copy";

    @Override
    public void insert(Reservation r) {
        String sql = "INSERT INTO RESERVATION (membership_no, title_id, placed_on, queue_position, status,"
                + " hold_expiry_date, held_copy) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = prepareInsert(sql)) {
            ps.setString(1, r.getMember().getMembershipNo());
            ps.setInt(2, r.getTitle().getTitleId());
            setDate(ps, 3, r.getPlacedOn());
            ps.setInt(4, r.getQueuePosition());
            ps.setString(5, r.getStatus().name());
            setDate(ps, 6, r.getHoldExpiryDate());
            setNullableString(ps, 7, r.getHeldCopy() == null ? null : r.getHeldCopy().getAccessionNo());
            ps.executeUpdate();
            r.assignId(generatedKey(ps));
        } catch (SQLException e) {
            throw fail("record the reservation", e);
        }
    }

    @Override
    public void update(Reservation r) {
        String sql = "UPDATE RESERVATION SET queue_position = ?, status = ?, hold_expiry_date = ?, held_copy = ?"
                + " WHERE reservation_id = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, r.getQueuePosition());
            ps.setString(2, r.getStatus().name());
            setDate(ps, 3, r.getHoldExpiryDate());
            setNullableString(ps, 4, r.getHeldCopy() == null ? null : r.getHeldCopy().getAccessionNo());
            ps.setInt(5, r.getReservationId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw fail("update reservation " + r.getReservationId(), e);
        }
    }

    @Override
    public void delete(int reservationId) {
        try (PreparedStatement ps = conn().prepareStatement("DELETE FROM RESERVATION WHERE reservation_id = ?")) {
            ps.setInt(1, reservationId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw fail("cancel the reservation", e);
        }
    }

    @Override
    public int countWaiting(Title title) {
        return count("count the queue", "SELECT COUNT(*) FROM RESERVATION WHERE title_id = ? AND status = 'WAITING'",
                title.getTitleId());
    }

    @Override
    public Reservation findNextWaiting(Title title) {
        List<Reservation> list = list("find the next reservation",
                SELECT + " WHERE r.title_id = ? AND r.status = 'WAITING' ORDER BY r.queue_position, r.reservation_id LIMIT 1",
                title, title.getTitleId());
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public List<Reservation> findWaitingByTitle(Title title) {
        return list("load the queue",
                SELECT + " WHERE r.title_id = ? AND r.status = 'WAITING' ORDER BY r.queue_position, r.reservation_id",
                title, title.getTitleId());
    }

    @Override
    public List<Reservation> findActiveByMember(Member member) {
        return list("load the member's reservations",
                SELECT + " WHERE r.membership_no = ? AND r.status IN ('WAITING', 'READY') ORDER BY r.placed_on",
                null, member.getMembershipNo());
    }

    @Override
    public Reservation findReadyByCopy(String accessionNo) {
        List<Reservation> list = list("find the hold on the copy",
                SELECT + " WHERE r.held_copy = ? AND r.status = 'READY'", null, accessionNo);
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public List<Reservation> findExpiredHolds(LocalDate today) {
        return list("load expired holds",
                SELECT + " WHERE r.status = 'READY' AND r.hold_expiry_date < ? ORDER BY r.hold_expiry_date",
                null, java.sql.Date.valueOf(today));
    }

    @Override
    public List<Reservation> findAllActive() {
        return list("load reservations",
                SELECT + " WHERE r.status IN ('WAITING', 'READY') ORDER BY r.status DESC, t.name, r.queue_position",
                null);
    }

    private List<Reservation> list(String action, String sql, Title knownTitle, Object... params) {
        List<Reservation> list = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs, knownTitle));
                }
            }
            return list;
        } catch (SQLException e) {
            throw fail(action, e);
        }
    }

    private Reservation map(ResultSet rs, Title knownTitle) throws SQLException {
        Title title = knownTitle != null ? knownTitle : Rows.title(rs);
        BookCopy held = rs.getString("bc_acc") == null ? null : Rows.copy(rs, title);
        return new Reservation(
                rs.getInt("reservation_id"),
                Rows.member(rs),
                title,
                date(rs, "placed_on"),
                rs.getInt("queue_position"),
                ReservationStatus.valueOf(rs.getString("r_status")),
                date(rs, "hold_expiry_date"),
                held);
    }

    @Override
    public Map<Integer, Integer> countWaitingByTitle() {
        Map<Integer, Integer> map = new LinkedHashMap<>();
        try (PreparedStatement ps = conn().prepareStatement(
                "SELECT title_id, COUNT(*) FROM RESERVATION WHERE status = 'WAITING' GROUP BY title_id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getInt(1), rs.getInt(2));
            }
            return map;
        } catch (SQLException e) {
            throw fail("count queues", e);
        }
    }
}
