package booknest.bl.domain;

/** PAYMENT.method */
public enum PaymentMethod {
    CARD("Card"), WALLET("Mobile wallet"), BANK("Bank transfer"), CASH("Cash at counter");

    private final String label;

    PaymentMethod(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
