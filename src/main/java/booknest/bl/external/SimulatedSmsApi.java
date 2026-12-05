package booknest.bl.external;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Stand-in for a third-party SMS provider's client library. Its method names do not match
 * our Notifier interface, which is why SmsNotifier adapts it (GoF Adapter). No real SMS is sent.
 */
public class SimulatedSmsApi {

    public static final int OK = 200;
    public static final int BAD_REQUEST = 400;

    private final List<String> outbox = new ArrayList<>();

    /** @return an HTTP-like status code, as such APIs usually do */
    public int sendText(String recipient, String body) {
        if (recipient == null || recipient.isBlank() || body == null || body.isBlank()) {
            return BAD_REQUEST;
        }
        outbox.add(recipient + ": " + body);
        return OK;
    }

    public List<String> getOutbox() {
        return Collections.unmodifiableList(outbox);
    }
}
