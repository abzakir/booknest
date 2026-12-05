package booknest.bl.external;

import booknest.bl.domain.Member;
import booknest.bl.domain.Notification;
import booknest.db.dao.NotificationDAO;

/**
 * Sends notifications by email - simulated: no real email leaves the computer,
 * the message is stored in the NOTIFICATION table and shown on the member dashboard.
 */
public class EmailNotifier implements Notifier {

    public static final String CHANNEL = "EMAIL";

    private final String smtpHost;
    private final NotificationDAO notificationDAO;

    public EmailNotifier(String smtpHost, NotificationDAO notificationDAO) {
        this.smtpHost = smtpHost;
        this.notificationDAO = notificationDAO;
    }

    @Override
    public boolean notify(Member member, String message) {
        if (member == null || member.getEmail() == null) {
            return false;
        }
        // Simulated SMTP send to member.getEmail() through smtpHost.
        notificationDAO.insert(new Notification(member.getMembershipNo(), CHANNEL, message));
        return true;
    }

    @Override
    public String getChannel() {
        return CHANNEL;
    }

    public String getSmtpHost() {
        return smtpHost;
    }
}
