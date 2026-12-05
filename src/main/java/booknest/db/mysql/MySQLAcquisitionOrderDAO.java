package booknest.db.mysql;

import booknest.bl.domain.AcquisitionOrder;
import booknest.bl.domain.BookSupplier;
import booknest.bl.domain.Librarian;
import booknest.bl.domain.OrderLine;
import booknest.bl.domain.OrderStatus;
import booknest.db.dao.AcquisitionOrderDAO;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC implementation of AcquisitionOrderDAO (tables ACQUISITION_ORDER and ORDER_LINE).
 * The lines are written and read together with their order (composition).
 */
public class MySQLAcquisitionOrderDAO extends MySQLBaseDAO implements AcquisitionOrderDAO {

    private static final String SELECT =
            "SELECT o.order_id, o.placed_on, o.status, o.placed_by, p.full_name AS p_name, p.email AS p_email,"
          + " p.counter_desk AS p_desk, s.supplier_id, s.name AS s_name, s.contact"
          + " FROM ACQUISITION_ORDER o"
          + " LEFT JOIN BOOK_SUPPLIER s ON s.supplier_id = o.supplier_id"
          + " LEFT JOIN STAFF p ON p.staff_id = o.placed_by";

    @Override
    public void insert(AcquisitionOrder o) {
        String sql = "INSERT INTO ACQUISITION_ORDER (supplier_id, placed_by, placed_on, status) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = prepareInsert(sql)) {
            if (o.getSupplier() == null) {
                ps.setNull(1, Types.INTEGER);
            } else {
                ps.setInt(1, o.getSupplier().getSupplierId());
            }
            ps.setString(2, o.getPlacedBy().getStaffId());
            setDate(ps, 3, o.getPlacedOn());
            ps.setString(4, o.getStatus().name());
            ps.executeUpdate();
            o.assignId(generatedKey(ps));
        } catch (SQLException e) {
            throw fail("save the order", e);
        }
        String lineSql = "INSERT INTO ORDER_LINE (order_id, title_id, copies_ordered, copies_received, estimated_price,"
                + " invoiced_price) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn().prepareStatement(lineSql)) {
            for (OrderLine line : o.getLines()) {
                ps.setInt(1, o.getOrderId());
                ps.setInt(2, line.getTitle().getTitleId());
                ps.setInt(3, line.getCopiesOrdered());
                ps.setInt(4, line.getCopiesReceived());
                ps.setDouble(5, line.getEstimatedPrice());
                if (line.getInvoicedPrice() > 0) {
                    ps.setDouble(6, line.getInvoicedPrice());
                } else {
                    ps.setNull(6, Types.DECIMAL);
                }
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            throw fail("save the order lines", e);
        }
    }

    @Override
    public void update(AcquisitionOrder o) {
        try (PreparedStatement ps = conn().prepareStatement(
                "UPDATE ACQUISITION_ORDER SET supplier_id = ?, status = ? WHERE order_id = ?")) {
            if (o.getSupplier() == null) {
                ps.setNull(1, Types.INTEGER);
            } else {
                ps.setInt(1, o.getSupplier().getSupplierId());
            }
            ps.setString(2, o.getStatus().name());
            ps.setInt(3, o.getOrderId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw fail("update order " + o.getOrderId(), e);
        }
        try (PreparedStatement ps = conn().prepareStatement(
                "UPDATE ORDER_LINE SET copies_received = ?, invoiced_price = ? WHERE order_id = ? AND title_id = ?")) {
            for (OrderLine line : o.getLines()) {
                ps.setInt(1, line.getCopiesReceived());
                if (line.getInvoicedPrice() > 0) {
                    ps.setDouble(2, line.getInvoicedPrice());
                } else {
                    ps.setNull(2, Types.DECIMAL);
                }
                ps.setInt(3, o.getOrderId());
                ps.setInt(4, line.getTitle().getTitleId());
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            throw fail("update the order lines", e);
        }
    }

    @Override
    public void delete(int orderId) {
        try (PreparedStatement ps = conn().prepareStatement("DELETE FROM ACQUISITION_ORDER WHERE order_id = ?")) {
            ps.setInt(1, orderId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw fail("delete order " + orderId, e);
        }
    }

    @Override
    public AcquisitionOrder findById(int orderId) {
        List<AcquisitionOrder> list = list(SELECT + " WHERE o.order_id = ?", orderId);
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public List<AcquisitionOrder> findAll() {
        return list(SELECT + " ORDER BY o.order_id DESC");
    }

    private List<AcquisitionOrder> list(String sql, Object... params) {
        List<AcquisitionOrder> orders = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BookSupplier supplier = null;
                    int supplierId = rs.getInt("supplier_id");
                    if (!rs.wasNull()) {
                        supplier = new BookSupplier(supplierId, rs.getString("s_name"), rs.getString("contact"));
                    }
                    String by = rs.getString("placed_by");
                    String byName = rs.getString("p_name");
                    Librarian placedBy = new Librarian(by, byName == null ? by : byName, rs.getString("p_email"),
                            rs.getString("p_desk"));
                    orders.add(new AcquisitionOrder(rs.getInt("order_id"), placedBy, supplier,
                            date(rs, "placed_on"), OrderStatus.valueOf(rs.getString("status"))));
                }
            }
        } catch (SQLException e) {
            throw fail("load orders", e);
        }
        for (AcquisitionOrder o : orders) {
            loadLines(o);
        }
        return orders;
    }

    private void loadLines(AcquisitionOrder o) {
        String sql = "SELECT ol.copies_ordered, ol.copies_received, ol.estimated_price, ol.invoiced_price, "
                + Rows.TITLE_COLS + " FROM ORDER_LINE ol JOIN TITLE t ON t.title_id = ol.title_id"
                + " WHERE ol.order_id = ? ORDER BY t.name";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, o.getOrderId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    o.restoreLine(Rows.title(rs), rs.getInt("copies_ordered"), rs.getInt("copies_received"),
                            rs.getDouble("estimated_price"), rs.getDouble("invoiced_price"));
                }
            }
        } catch (SQLException e) {
            throw fail("load the lines of order " + o.getOrderId(), e);
        }
    }
}
