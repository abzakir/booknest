package booknest.db.mysql;

import booknest.bl.domain.BookSupplier;
import booknest.db.dao.SupplierDAO;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** JDBC implementation of SupplierDAO (table BOOK_SUPPLIER). */
public class MySQLSupplierDAO extends MySQLBaseDAO implements SupplierDAO {

    @Override
    public List<BookSupplier> findAll() {
        List<BookSupplier> list = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(
                "SELECT supplier_id, name, contact FROM BOOK_SUPPLIER ORDER BY name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new BookSupplier(rs.getInt(1), rs.getString(2), rs.getString(3)));
            }
            return list;
        } catch (SQLException e) {
            throw fail("load suppliers", e);
        }
    }

    @Override
    public BookSupplier findById(int supplierId) {
        try (PreparedStatement ps = conn().prepareStatement(
                "SELECT supplier_id, name, contact FROM BOOK_SUPPLIER WHERE supplier_id = ?")) {
            ps.setInt(1, supplierId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new BookSupplier(rs.getInt(1), rs.getString(2), rs.getString(3)) : null;
            }
        } catch (SQLException e) {
            throw fail("load the supplier", e);
        }
    }
}
