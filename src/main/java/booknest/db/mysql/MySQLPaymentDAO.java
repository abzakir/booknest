package booknest.db.mysql;

import booknest.bl.domain.Payment;
import booknest.bl.domain.PaymentMethod;
import booknest.bl.domain.PaymentStatus;
import booknest.db.dao.PaymentDAO;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** JDBC implementation of PaymentDAO (table PAYMENT). */
public class MySQLPaymentDAO extends MySQLBaseDAO implements PaymentDAO {

    @Override
    public void insert(Payment p) {
        String sql = "INSERT INTO PAYMENT (membership_no, amount, paid_on, method, authorisation_ref, status)"
                + " VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = prepareInsert(sql)) {
            ps.setString(1, p.getMember().getMembershipNo());
            ps.setDouble(2, p.getAmount());
            setTimestamp(ps, 3, p.getPaidOn());
            ps.setString(4, p.getMethod().name());
            setNullableString(ps, 5, p.getAuthorisationRef());
            ps.setString(6, p.getStatus().name());
            ps.executeUpdate();
            p.assignId(generatedKey(ps));
        } catch (SQLException e) {
            throw fail("record the payment", e);
        }
    }

    @Override
    public List<Payment> findBetween(LocalDate from, LocalDate to) {
        String sql = "SELECT p.payment_id, p.amount, p.paid_on, p.method, p.authorisation_ref, p.status AS p_status, "
                + Rows.MEMBER_COLS
                + " FROM PAYMENT p JOIN MEMBER m ON m.membership_no = p.membership_no" + Rows.MEMBER_JOIN
                + " WHERE DATE(p.paid_on) BETWEEN ? AND ? ORDER BY p.paid_on";
        List<Payment> list = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            setDate(ps, 1, from);
            setDate(ps, 2, to);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Payment(rs.getInt("payment_id"), Rows.member(rs), rs.getDouble("amount"),
                            timestamp(rs, "paid_on"), rs.getString("authorisation_ref"),
                            PaymentMethod.valueOf(rs.getString("method")),
                            PaymentStatus.valueOf(rs.getString("p_status"))));
                }
            }
            return list;
        } catch (SQLException e) {
            throw fail("load payments for the period", e);
        }
    }
}
