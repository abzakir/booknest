package booknest.bl.external;

import booknest.db.dao.NotificationDAO;

/**
 * GoF: Factory - picks the Notifier for the channel the Administrator chose (APP_SETTING NOTIFY_CHANNEL).
 * Callers only ever see the Notifier interface.
 */
public final class NotifierFactory {

    public static final String SMTP_HOST = "smtp.booknest.local";
    public static final String SMS_GATEWAY = "https://sms.booknest.local/api";

    private NotifierFactory() {
    }

    public static Notifier create(String channel, NotificationDAO notificationDAO) {
        if (SmsNotifier.CHANNEL.equalsIgnoreCase(channel)) {
            return new SmsNotifier(SMS_GATEWAY, new SimulatedSmsApi(), notificationDAO);
        }
        return new EmailNotifier(SMTP_HOST, notificationDAO);
    }
}
