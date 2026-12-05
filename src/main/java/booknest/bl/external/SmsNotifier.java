package booknest.bl.external;

import booknest.bl.domain.Member;
import booknest.bl.domain.Notification;
import booknest.db.dao.NotificationDAO;

/**
 * GoF: Adapter - adapts SimulatedSmsApi.sendText(recipient, body) : int to Notifier.notify(member, message) : Boolean.
 */
public class SmsNotifier implements Notifier {

    public static final String CHANNEL = "SMS";

    private final String gatewayUrl;
    private final SimulatedSmsApi smsApi;          // the adaptee
    private final NotificationDAO notificationDAO;

    public SmsNotifier(String gatewayUrl, SimulatedSmsApi smsApi, NotificationDAO notificationDAO) {
        this.gatewayUrl = gatewayUrl;
        this.smsApi = smsApi;
        this.notificationDAO = notificationDAO;
    }

    @Override
    public boolean notify(Member member, String message) {
        if (member == null) {
            return false;
        }
        String text = message.length() > 160 ? message.substring(0, 157) + "..." : message;
        int status = smsApi.sendText(member.getMembershipNo(), text);   // translate the call
        if (status != SimulatedSmsApi.OK) {
            return false;                                               // translate the result
        }
        notificationDAO.insert(new Notification(member.getMembershipNo(), CHANNEL, text));
        return true;
    }

    @Override
    public String getChannel() {
        return CHANNEL;
    }

    public String getGatewayUrl() {
        return gatewayUrl;
    }
}
