package booknest.bl.external;

import booknest.bl.domain.PaymentDetails;
import booknest.bl.exception.BusinessRuleException;

/**
 * GoF: Adapter - adapts SimulatedCardProcessor.submitCharge(merchant, paisa, account, expiry, cvv) : Response
 * to PaymentGateway.requestAuthorisation(amount, details) : String.
 * The card details are passed straight through and never stored (UC-7 special requirement).
 */
public class CardPaymentGateway implements PaymentGateway {

    private final String merchantId;
    private final SimulatedCardProcessor processor;   // the adaptee

    public CardPaymentGateway(String merchantId, SimulatedCardProcessor processor) {
        this.merchantId = merchantId;
        this.processor = processor;
    }

    @Override
    public String requestAuthorisation(double amount, PaymentDetails details)
            throws BusinessRuleException, GatewayTimeoutException {
        long paisa = Math.round(amount * 100);                                   // translate the amount
        SimulatedCardProcessor.Response r = processor.submitCharge(merchantId, paisa,
                details.getAccountNumber(), details.getExpiry(), details.getSecurityCode());
        switch (r.getCode()) {                                                    // translate the result
            case SimulatedCardProcessor.APPROVED:
                return "AUTH-" + r.getTransactionId();
            case SimulatedCardProcessor.NO_REPLY:
                throw new GatewayTimeoutException("The payment gateway did not reply.", "REQ-" + r.getTransactionId());
            default:
                throw new BusinessRuleException("The payment gateway refused the payment (" + r.getMessage()
                        + "). The charges are still unpaid - try another method.");
        }
    }

    public String getMerchantId() {
        return merchantId;
    }
}
