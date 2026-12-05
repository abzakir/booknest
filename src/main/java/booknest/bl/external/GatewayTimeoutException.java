package booknest.bl.external;

/** The payment gateway did not answer in time (UC-7 extension 1c). Carries the request reference. */
public class GatewayTimeoutException extends Exception {

    private final String requestRef;

    public GatewayTimeoutException(String message, String requestRef) {
        super(message);
        this.requestRef = requestRef;
    }

    public String getRequestRef() {
        return requestRef;
    }
}
