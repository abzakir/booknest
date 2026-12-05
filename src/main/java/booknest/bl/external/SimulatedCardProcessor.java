package booknest.bl.external;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Stand-in for a third-party card processor's client library (no real money moves).
 * Its API uses different names and types (paisa, response codes) from our PaymentGateway,
 * so CardPaymentGateway adapts it (GoF Adapter).
 *
 * Test accounts: a number ending in 0002 is declined, one ending in 0003 gets no reply,
 * every other valid number is approved.
 */
public class SimulatedCardProcessor {

    public static final String APPROVED = "00";
    public static final String DECLINED = "05";
    public static final String NO_REPLY = "91";

    /** The processor's own response type. */
    public static final class Response {
        private final String code;
        private final String transactionId;
        private final String message;

        Response(String code, String transactionId, String message) {
            this.code = code;
            this.transactionId = transactionId;
            this.message = message;
        }

        public String getCode() {
            return code;
        }

        public String getTransactionId() {
            return transactionId;
        }

        public String getMessage() {
            return message;
        }
    }

    public Response submitCharge(String merchant, long amountInPaisa, String account, String expiry, String cvv) {
        String txn = "TXN" + ThreadLocalRandom.current().nextInt(10_000_000, 99_999_999);
        if (amountInPaisa <= 0) {
            return new Response(DECLINED, txn, "Invalid amount");
        }
        if (account.endsWith("0002")) {
            return new Response(DECLINED, txn, "Do not honour - insufficient funds");
        }
        if (account.endsWith("0003")) {
            return new Response(NO_REPLY, txn, "Issuer unavailable - no reply");
        }
        return new Response(APPROVED, txn, "Approved");
    }
}
