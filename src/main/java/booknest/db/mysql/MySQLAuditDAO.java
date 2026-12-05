package booknest.db.mysql;

import booknest.bl.service.AuditTrail;
import booknest.db.dao.AuditDAO;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** JDBC implementation of AuditDAO (table AUDIT_ENTRY). */
public class MySQLAuditDAO extends MySQLBaseDAO implements AuditDAO {

    private static final String SELECT = "SELECT entry_id, staff_id, action, target, logged_at FROM AUDIT_ENTRY";

    @Override
    public void insert(AuditTrail.Entry e) {
        String sql = "INSERT INTO AUDIT_ENTRY (staff_id, action, target, logged_at) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = prepareInsert(sql)) {
            setNullableString(ps, 1, e.getStaffId());
            ps.setString(2, e.getAction());
            ps.setString(3, e.getTarget());
            setTimestamp(ps, 4, e.getLoggedAt());
            ps.executeUpdate();
            e.assignId(generatedKey(ps));
        } catch (SQLException ex) {
            throw fail("write the audit log", ex);
        }
    }

    @Override
    public List<AuditTrail.Entry> findByTarget(String targetText, int limit) {
        return list(SELECT + " WHERE target LIKE ? ORDER BY logged_at DESC, entry_id DESC LIMIT ?",
                "%" + targetText + "%", limit);
    }

    @Override
    public List<AuditTrail.Entry> findRecent(int limit) {
        return list(SELECT + " ORDER BY logged_at DESC, entry_id DESC LIMIT ?", limit);
    }

    private List<AuditTrail.Entry> list(String sql, Object... params) {
        List<AuditTrail.Entry> list = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new AuditTrail.Entry(rs.getInt("entry_id"), rs.getString("staff_id"),
                            rs.getString("action"), rs.getString("target"), timestamp(rs, "logged_at")));
                }
            }
            return list;
        } catch (SQLException e) {
            throw fail("read the audit log", e);
        }
    }
}
