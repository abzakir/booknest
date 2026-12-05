package booknest.bl.domain;

import java.util.Objects;

/**
 * One title on an order, with copies ordered and received.
 * Part of the AcquisitionOrder composition: the constructors are package-private,
 * so only AcquisitionOrder can create a line.
 */
public class OrderLine {

    private final Title title;          // for (0..* lines, 1 title)
    private final int copiesOrdered;
    private int copiesReceived;
    private final double estimatedPrice;
    private double invoicedPrice;

    OrderLine(Title title, int copiesOrdered, double estimatedPrice) {
        this(title, copiesOrdered, 0, estimatedPrice, 0);
    }

    OrderLine(Title title, int copiesOrdered, int copiesReceived, double estimatedPrice, double invoicedPrice) {
        if (copiesOrdered < 1) {
            throw new IllegalArgumentException("At least one copy must be ordered");
        }
        if (copiesReceived < 0 || copiesReceived > copiesOrdered) {
            throw new IllegalArgumentException("Copies received must be between 0 and " + copiesOrdered);
        }
        if (estimatedPrice < 0) {
            throw new IllegalArgumentException("Price cannot be negative");
        }
        this.title = Objects.requireNonNull(title);
        this.copiesOrdered = copiesOrdered;
        this.copiesReceived = copiesReceived;
        this.estimatedPrice = estimatedPrice;
        this.invoicedPrice = invoicedPrice;
    }

    /** Class diagram: + outstandingCopies() : Integer */
    public int outstandingCopies() {
        return copiesOrdered - copiesReceived;
    }

    /** Class diagram: + lineCost() : Double. Invoiced price once known, otherwise the estimate. */
    public double lineCost() {
        double unit = invoicedPrice > 0 ? invoicedPrice : estimatedPrice;
        return Math.round(copiesOrdered * unit * 100) / 100.0;
    }

    void receive(int copies) {
        if (copies < 1) {
            throw new IllegalArgumentException("At least one copy must be delivered");
        }
        if (copies > outstandingCopies()) {
            throw new IllegalArgumentException("Only " + outstandingCopies() + " copies of "
                    + title.getName() + " are still outstanding");
        }
        copiesReceived += copies;
        if (invoicedPrice == 0) {
            invoicedPrice = estimatedPrice;
        }
    }

    public Title getTitle() {
        return title;
    }

    public int getCopiesOrdered() {
        return copiesOrdered;
    }

    public int getCopiesReceived() {
        return copiesReceived;
    }

    public double getEstimatedPrice() {
        return estimatedPrice;
    }

    public double getInvoicedPrice() {
        return invoicedPrice;
    }
}
