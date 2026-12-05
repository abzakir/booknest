package booknest.db.mysql;

import booknest.bl.domain.Charge;
import booknest.bl.domain.ChargeType;
import booknest.bl.domain.Loan;
import booknest.bl.domain.Member;
import booknest.bl.domain.OverdueFine;
import booknest.bl.domain.ReplacementCharge;
import booknest.db.dao.ChargeDAO;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC implementation of ChargeDAO. The Charge hierarchy is stored in one CHARGE table:
 * subclass-only columns (days_late, daily_rate / copy_condition, assessed_by) are NULL
 * for the other subclass, and charge_type decides which subclass a row becomes.
 */
public class MySQLChargeDAO extends MySQLBaseDAO implements ChargeDAO {

    private static final String SELECT =
            "SELECT ch.charge_id, ch.charge_type, ch.amount, ch.raised_on, ch.settled, ch.payment_id, ch.days_late,"
          + " ch.daily_rate, ch.copy_condition AS ch_cond, ch.assessed_by, "
          + Rows.MEMBER_COLS + ", " + Rows.LOAN_COLS + ", " + Rows.TITLE_COLS + ", " + Rows.COPY_COLS
          + " FROM CHARGE ch"
          + " JOIN MEMBER m ON m.membership_no = ch.membership_no" + Rows.MEMBER_JOIN
          + " LEFT JOIN LOAN l ON l.loan_id = ch.loan_id"
          + " LEFT JOIN BOOK_COPY bc ON bc.accession_no = l.accession_no"
          + " LEFT JOIN TITLE t ON t.title_id = bc.title_id"
          + " LEFT JOIN STAFF ib ON ib.staff_id = l.issued_by";

    @Override
    public void insert(Charge c) {
        String sql = "INSERT INTO CHARGE (membership_no, loan_id, charge_type, amount, raised_on, settled, payment_id,"
                + " days_late, daily_rate, copy_condition, assessed_by) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = prepareInsert(sql)) {
            ps.setString(1, c.getMember().getMembershipNo());
            if (c.getLoan() == null) {
                ps.setNull(2, Types.INTEGER);
            } else {
                ps.setInt(2, c.getLoan().getLoanId());
            }
            ps.setString(3, c.getChargeType().name());
            ps.setDouble(4, c.getAmount());
            setDate(ps, 5, c.getRaisedOn());
            ps.setBoolean(6, c.isSettled());
            setNullableInt(ps, 7, c.getPaymentId());
            if (c instanceof OverdueFine fine) {
                ps.setInt(8, fine.getDaysLate());
                ps.setDouble(9, fine.getDailyRate());
                ps.setNull(10, Types.VARCHAR);
                ps.setNull(11, Types.VARCHAR);
            } else if (c instanceof ReplacementCharge rc) {
                ps.setNull(8, Types.INTEGER);
                ps.setNull(9, Types.DECIMAL);
                setNullableString(ps, 10, rc.getCopyCondition());
                setNullableString(ps, 11, rc.getAssessedBy());
            }
            ps.executeUpdate();
            c.assignId(generatedKey(ps));
        } catch (SQLException e) {
            throw fail("add the charge to the account", e);
        }
    }

    @Override
    public void update(Charge c) {
        try (PreparedStatement ps = conn().prepareStatement(
                "UPDATE CHARGE SET settled = ?, payment_id = ? WHERE charge_id = ?")) {
            ps.setBoolean(1, c.isSettled());
            setNullableInt(ps, 2, c.getPaymentId());
            ps.setInt(3, c.getChargeId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw fail("update charge " + c.getChargeId(), e);
        }
    }

    @Override
    public List<Charge> findOutstandingByMember(Member member) {
        return list("load outstanding charges",
                SELECT + " WHERE ch.membership_no = ? AND ch.settled = FALSE ORDER BY ch.raised_on, ch.charge_id",
                member, member.getMembershipNo());
    }

    @Override
    public List<Charge> findByMember(Member member) {
        return list("load charges",
                SELECT + " WHERE ch.membership_no = ? ORDER BY ch.raised_on DESC, ch.charge_id DESC",
                member, member.getMembershipNo());
    }

    @Override
    public List<Charge> findRaisedBetween(LocalDate from, LocalDate to) {
        return list("load charges for the period",
                SELECT + " WHERE ch.raised_on BETWEEN ? AND ? ORDER BY ch.raised_on",
                null, java.sql.Date.valueOf(from), java.sql.Date.valueOf(to));
    }

    @Override
    public double sumOutstanding() {
        try (PreparedStatement ps = conn().prepareStatement(
                "SELECT COALESCE(SUM(amount), 0) FROM CHARGE WHERE settled = FALSE");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0;
        } catch (SQLException e) {
            throw fail("total the outstanding charges", e);
        }
    }

    private List<Charge> list(String action, String sql, Member knownMember, Object... params) {
        List<Charge> list = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs, knownMember));
                }
            }
            return list;
        } catch (SQLException e) {
            throw fail(action, e);
        }
    }

    /** Polymorphic mapping: the row becomes an OverdueFine or a ReplacementCharge. */
    private Charge map(ResultSet rs, Member knownMember) throws SQLException {
        Member member = knownMember != null ? knownMember : Rows.member(rs);
        rs.getInt("loan_id");
        Loan loan = rs.wasNull() ? null : Rows.loan(rs, member, null);
        int id = rs.getInt("charge_id");
        double amount = rs.getDouble("amount");
        LocalDate raised = date(rs, "raised_on");
        boolean settled = rs.getBoolean("settled");
        int paymentId = rs.getInt("payment_id");
        if (ChargeType.valueOf(rs.getString("charge_type")) == ChargeType.OVERDUE) {
            return new OverdueFine(id, member, loan, amount, raised, settled, paymentId,
                    rs.getInt("days_late"), rs.getDouble("daily_rate"));
        }
        String cond = rs.getString("ch_cond");
        return new ReplacementCharge(id, member, loan, amount, raised, settled, paymentId,
                cond == null ? "LOST" : cond, rs.getString("assessed_by"));
    }
}
