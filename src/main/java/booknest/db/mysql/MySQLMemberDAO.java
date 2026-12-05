package booknest.db.mysql;

import booknest.bl.domain.Member;
import booknest.db.dao.MemberDAO;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** JDBC implementation of MemberDAO (table MEMBER). */
public class MySQLMemberDAO extends MySQLBaseDAO implements MemberDAO {

    private static final String SELECT = "SELECT " + Rows.MEMBER_COLS + " FROM MEMBER m" + Rows.MEMBER_JOIN;

    @Override
    public Member findByMembershipNo(String membershipNo) {
        return findOne("find member " + membershipNo, SELECT + " WHERE m.membership_no = ?", membershipNo);
    }

    @Override
    public Member findByInstitutionalId(String institutionalId) {
        return findOne("check the university ID", SELECT + " WHERE m.institutional_id = ?", institutionalId);
    }

    private Member findOne(String action, String sql, String param) {
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Rows.member(rs) : null;
            }
        } catch (SQLException e) {
            throw fail(action, e);
        }
    }

    @Override
    public List<Member> search(String text) {
        String sql = SELECT + " WHERE m.membership_no LIKE ? OR m.institutional_id LIKE ? OR m.full_name LIKE ?"
                + " ORDER BY m.full_name LIMIT 50";
        String like = "%" + text.trim() + "%";
        List<Member> list = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(Rows.member(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw fail("search members", e);
        }
    }

    @Override
    public void insert(Member m, String passwordHash) {
        String sql = "INSERT INTO MEMBER (membership_no, category_id, full_name, institutional_id, email, status,"
                + " registered_on, expiry_date, registered_by, deposit_paid, password_hash)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, m.getMembershipNo());
            ps.setInt(2, m.getCategory().getCategoryId());
            ps.setString(3, m.getFullName());
            ps.setString(4, m.getInstitutionalId());
            ps.setString(5, m.getEmail());
            ps.setString(6, m.getStatus().name());
            setDate(ps, 7, m.getRegisteredOn());
            setDate(ps, 8, m.getExpiryDate());
            setNullableString(ps, 9, m.getRegisteredBy() == null ? null : m.getRegisteredBy().getStaffId());
            ps.setBoolean(10, m.isDepositPaid());
            ps.setString(11, passwordHash);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw fail("register the member", e);
        }
    }

    @Override
    public void update(Member m) {
        String sql = "UPDATE MEMBER SET category_id = ?, full_name = ?, email = ?, status = ?, expiry_date = ?,"
                + " deposit_paid = ? WHERE membership_no = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, m.getCategory().getCategoryId());
            ps.setString(2, m.getFullName());
            ps.setString(3, m.getEmail());
            ps.setString(4, m.getStatus().name());
            setDate(ps, 5, m.getExpiryDate());
            ps.setBoolean(6, m.isDepositPaid());
            ps.setString(7, m.getMembershipNo());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw fail("update the member", e);
        }
    }

    @Override
    public String nextMembershipNo() {
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING(membership_no, 4) AS UNSIGNED)), 10000)"
                + " FROM MEMBER WHERE membership_no LIKE 'BN-%'";
        try (PreparedStatement ps = conn().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int last = rs.next() ? rs.getInt(1) : 10000;
            return String.format("BN-%05d", last + 1);
        } catch (SQLException e) {
            throw fail("create a membership number", e);
        }
    }

    @Override
    public String findPasswordHash(String membershipNo) {
        try (PreparedStatement ps = conn().prepareStatement(
                "SELECT password_hash FROM MEMBER WHERE membership_no = ?")) {
            ps.setString(1, membershipNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        } catch (SQLException e) {
            throw fail("check the password", e);
        }
    }

    @Override
    public int countAll() {
        return count("count members", "SELECT COUNT(*) FROM MEMBER");
    }

    @Override
    public Map<String, Integer> countByCategory() {
        String sql = "SELECT c.name, COUNT(m.membership_no) FROM MEMBERSHIP_CATEGORY c"
                + " LEFT JOIN MEMBER m ON m.category_id = c.category_id GROUP BY c.category_id, c.name ORDER BY c.category_id";
        Map<String, Integer> map = new LinkedHashMap<>();
        try (PreparedStatement ps = conn().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString(1), rs.getInt(2));
            }
            return map;
        } catch (SQLException e) {
            throw fail("count members per category", e);
        }
    }
}
