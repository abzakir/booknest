package booknest.db.mysql;

import booknest.bl.domain.Notification;
import booknest.db.dao.NotificationDAO;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** JDBC implementation of NotificationDAO (table NOTIFICATION). */
public class MySQLNotificationDAO extends MySQLBaseDAO implements NotificationDAO {

    @Override
    public void insert(Notification n) {
        String sql = "INSERT INTO NOTIFICATION (membership_no, channel, message, sent_at) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, n.getMembershipNo());
            ps.setString(2, n.getChannel());
            ps.setString(3, n.getMessage());
            setTimestamp(ps, 4, n.getSentAt());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw fail("store the notification", e);
        }
    }

    @Override
    public List<Notification> findByMember(String membershipNo, int limit) {
        String sql = "SELECT notification_id, membership_no, channel, message, sent_at FROM NOTIFICATION"
                + " WHERE membership_no = ? ORDER BY sent_at DESC, notification_id DESC LIMIT ?";
        List<Notification> list = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, membershipNo);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Notification(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4),
                            timestamp(rs, "sent_at")));
                }
            }
            return list;
        } catch (SQLException e) {
            throw fail("load notifications", e);
        }
    }
}
