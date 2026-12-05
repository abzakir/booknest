package booknest.bl.external;

import booknest.bl.domain.PaymentDetails;
import booknest.bl.exception.BusinessRuleException;

/**
 * The Payment Gateway actor seen through one stable interface.
 * GRASP: Protected Variations - another bank or wallet provider only needs a new implementation.
 */
public interface PaymentGateway {

    /**
     * Class diagram: + requestAuthorisation(amount, details) : String. SD-07 3.1.
     * @return the authorisation reference
     * @throws BusinessRuleException  the gateway refused the payment (UC-7 extension 1b)
     * @throws GatewayTimeoutException the gateway did not reply (UC-7 extension 1c)
     */
    String requestAuthorisation(double amount, PaymentDetails details)
            throws BusinessRuleException, GatewayTimeoutException;
}
