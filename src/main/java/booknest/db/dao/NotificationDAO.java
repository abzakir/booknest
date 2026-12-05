package booknest.db.dao;

import booknest.bl.domain.Notification;

import java.util.List;

/** Table NOTIFICATION: every simulated email / SMS / app message is stored here. */
public interface NotificationDAO {

    void insert(Notification notification);

    List<Notification> findByMember(String membershipNo, int limit);
}
