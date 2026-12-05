package booknest.db.mysql;

import booknest.bl.domain.Librarian;
import booknest.bl.domain.LibraryAdministrator;
import booknest.bl.domain.Staff;
import booknest.db.dao.StaffDAO;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC implementation of StaffDAO. One STAFF table holds the hierarchy:
 * the role column decides whether a row becomes a Librarian or a LibraryAdministrator.
 */
public class MySQLStaffDAO extends MySQLBaseDAO implements StaffDAO {

    private static final String SELECT =
            "SELECT staff_id, full_name, email, role, counter_desk, authority_level FROM STAFF";

    @Override
    public Staff findById(String staffId) {
        try (PreparedStatement ps = conn().prepareStatement(SELECT + " WHERE staff_id = ?")) {
            ps.setString(1, staffId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw fail("load the staff account", e);
        }
    }

    @Override
    public String findPasswordHash(String staffId) {
        try (PreparedStatement ps = conn().prepareStatement(
                "SELECT password_hash FROM STAFF WHERE staff_id = ? AND is_active = TRUE")) {
            ps.setString(1, staffId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        } catch (SQLException e) {
            throw fail("check the password", e);
        }
    }

    @Override
    public List<Staff> findAll() {
        List<Staff> list = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(SELECT + " ORDER BY staff_id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
            return list;
        } catch (SQLException e) {
            throw fail("load staff", e);
        }
    }

    /** Polymorphic mapping: the subclass is chosen from the role column. */
    private Staff map(ResultSet rs) throws SQLException {
        String role = rs.getString("role");
        if (LibraryAdministrator.ROLE.equals(role)) {
            return new LibraryAdministrator(rs.getString("staff_id"), rs.getString("full_name"),
                    rs.getString("email"), rs.getString("authority_level"));
        }
        return new Librarian(rs.getString("staff_id"), rs.getString("full_name"),
                rs.getString("email"), rs.getString("counter_desk"));
    }
}
