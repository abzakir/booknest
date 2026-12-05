package booknest.bl.domain;

/**
 * The "paymentDetails" parameter of providePayment(paymentDetails) (SSD UC-7).
 * Card numbers are only passed to the gateway, never stored (UC-7 special requirement).
 */
public final class PaymentDetails {

    private final PaymentMethod method;
    private final String accountNumber;   // card number, wallet number or bank reference
    private final String expiry;          // MM/YY for cards
    private final String securityCode;    // CVV for cards

    public PaymentDetails(PaymentMethod method, String accountNumber, String expiry, String securityCode) {
        this.method = method;
        this.accountNumber = accountNumber == null ? "" : accountNumber.replace(" ", "").replace("-", "");
        this.expiry = expiry == null ? "" : expiry.trim();
        this.securityCode = securityCode == null ? "" : securityCode.trim();
    }

    public static PaymentDetails cash() {
        return new PaymentDetails(PaymentMethod.CASH, "", "", "");
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getExpiry() {
        return expiry;
    }

    public String getSecurityCode() {
        return securityCode;
    }

    /** Only the last four digits are ever shown. */
    public String masked() {
        if (accountNumber.length() <= 4) {
            return accountNumber;
        }
        return "**** " + accountNumber.substring(accountNumber.length() - 4);
    }
}
