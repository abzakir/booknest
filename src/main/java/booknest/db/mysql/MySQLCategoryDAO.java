package booknest.db.mysql;

import booknest.bl.domain.MembershipCategory;
import booknest.db.dao.CategoryDAO;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** JDBC implementation of CategoryDAO (table MEMBERSHIP_CATEGORY). */
public class MySQLCategoryDAO extends MySQLBaseDAO implements CategoryDAO {

    private static final String SELECT = "SELECT " + Rows.CATEGORY_COLS + " FROM MEMBERSHIP_CATEGORY c";

    @Override
    public List<MembershipCategory> findAll() {
        List<MembershipCategory> list = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(SELECT + " ORDER BY c.category_id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(Rows.category(rs));
            }
            return list;
        } catch (SQLException e) {
            throw fail("load membership categories", e);
        }
    }

    @Override
    public MembershipCategory findById(int categoryId) {
        try (PreparedStatement ps = conn().prepareStatement(SELECT + " WHERE c.category_id = ?")) {
            ps.setInt(1, categoryId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Rows.category(rs) : null;
            }
        } catch (SQLException e) {
            throw fail("load the membership category", e);
        }
    }
}
