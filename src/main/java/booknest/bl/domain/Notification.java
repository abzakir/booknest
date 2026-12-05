package booknest.bl.domain;

import java.time.LocalDateTime;

/** A message sent to a member by a Notifier (simulated email / SMS / in-app). */
public class Notification {

    private final int notificationId;
    private final String membershipNo;
    private final String channel;
    private final String message;
    private final LocalDateTime sentAt;

    public Notification(String membershipNo, String channel, String message) {
        this(0, membershipNo, channel, message, LocalDateTime.now());
    }

    public Notification(int notificationId, String membershipNo, String channel, String message, LocalDateTime sentAt) {
        this.notificationId = notificationId;
        this.membershipNo = membershipNo;
        this.channel = channel;
        this.message = message.length() > 500 ? message.substring(0, 500) : message;
        this.sentAt = sentAt;
    }

    public int getNotificationId() {
        return notificationId;
    }

    public String getMembershipNo() {
        return membershipNo;
    }

    public String getChannel() {
        return channel;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getSentAt() {
        return sentAt;
    }
}
