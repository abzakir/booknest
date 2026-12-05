package booknest.bl.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * An order placed on a supplier for new copies.
 *
 * Composition: the order owns its OrderLines. Lines are created only inside this class
 * (OrderLine's constructor is package-private) and are deleted with the order
 * (ON DELETE CASCADE in ORDER_LINE).
 * GRASP: Creator - AcquisitionOrder contains OrderLines, so it creates them (SD-11 2.2).
 * GRASP: Information Expert - totalCommitted(), isComplete(), receive(line, copies).
 */
public class AcquisitionOrder {

    private int orderId;
    private final LocalDate placedOn;
    private OrderStatus status;
    private double committedAmount;

    private BookSupplier supplier;                            // sent to  (0..* orders, 1 supplier)
    private final Staff placedBy;                             // places   (1 librarian, 0..* orders)
    private final List<OrderLine> lines = new ArrayList<>();  // contains (1 order, 1..* lines)

    /** SD-11 2.1 create(librarian, today): a new order starts as a draft. */
    public AcquisitionOrder(Staff librarian, LocalDate today) {
        this(0, librarian, null, today, OrderStatus.DRAFT);
    }

    /** Used by the DAO to rebuild a stored order. */
    public AcquisitionOrder(int orderId, Staff placedBy, BookSupplier supplier, LocalDate placedOn, OrderStatus status) {
        this.orderId = orderId;
        this.placedBy = placedBy;
        this.supplier = supplier;
        this.placedOn = placedOn;
        this.status = Objects.requireNonNull(status);
    }

    /** SD-11 2.2 create(title, copies, estimatedPrice). */
    public OrderLine addLine(Title title, int copies, double estimatedPrice) {
        if (status != OrderStatus.DRAFT) {
            throw new IllegalStateException("Lines can only be added to a draft order");
        }
        if (lineFor(title.getTitleId()) != null) {
            throw new IllegalArgumentException(title.getName() + " is already on this order");
        }
        OrderLine line = new OrderLine(title, copies, estimatedPrice);
        lines.add(line);
        committedAmount = totalCommitted();
        return line;
    }

    /** Used by the DAO to rebuild the stored lines of this order. */
    public void restoreLine(Title title, int copiesOrdered, int copiesReceived, double estimatedPrice, double invoicedPrice) {
        lines.add(new OrderLine(title, copiesOrdered, copiesReceived, estimatedPrice, invoicedPrice));
        committedAmount = totalCommitted();
    }

    /**
     * Class diagram: + totalCommitted() : Double. SD-11 2.3.
     * The amount still set aside: copies not yet received at their estimated price.
     */
    public double totalCommitted() {
        double total = 0;
        for (OrderLine line : lines) {
            total += line.outstandingCopies() * line.getEstimatedPrice();
        }
        return Math.round(total * 100) / 100.0;
    }

    /** Full value of the order (all copies, invoiced price where known). */
    public double totalCost() {
        double total = 0;
        for (OrderLine line : lines) {
            total += line.lineCost();
        }
        return Math.round(total * 100) / 100.0;
    }

    /** UC-11 step 6: the order is confirmed and sent to the supplier. */
    public void place(BookSupplier chosenSupplier) {
        if (status != OrderStatus.DRAFT) {
            throw new IllegalStateException("Order " + orderId + " has already been placed");
        }
        if (lines.isEmpty()) {
            throw new IllegalStateException("An order needs at least one title");
        }
        this.supplier = Objects.requireNonNull(chosenSupplier);
        this.status = OrderStatus.PLACED;
    }

    /** Class diagram: + receive(line, copies). SD-11 4.2 (UC-11 extension 1b: partial delivery). */
    public void receive(OrderLine line, int copies) {
        if (status != OrderStatus.PLACED && status != OrderStatus.PARTIAL) {
            throw new IllegalStateException("Order " + orderId + " is " + status + " and cannot receive copies");
        }
        if (!lines.contains(line)) {
            throw new IllegalArgumentException("That line is not part of order " + orderId);
        }
        line.receive(copies);
        status = isComplete() ? OrderStatus.COMPLETE : OrderStatus.PARTIAL;
        committedAmount = totalCommitted();
    }

    /** Class diagram: + isComplete() : Boolean */
    public boolean isComplete() {
        for (OrderLine line : lines) {
            if (line.outstandingCopies() > 0) {
                return false;
            }
        }
        return !lines.isEmpty();
    }

    public boolean isDraft() {
        return status == OrderStatus.DRAFT;
    }

    public OrderLine lineFor(int titleId) {
        for (OrderLine line : lines) {
            if (line.getTitle().getTitleId() == titleId) {
                return line;
            }
        }
        return null;
    }

    public int getOrderId() {
        return orderId;
    }

    public void assignId(int orderId) {
        if (this.orderId != 0) {
            throw new IllegalStateException("Order already has id " + this.orderId);
        }
        this.orderId = orderId;
    }

    public LocalDate getPlacedOn() {
        return placedOn;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public double getCommittedAmount() {
        return committedAmount;
    }

    public BookSupplier getSupplier() {
        return supplier;
    }

    public Staff getPlacedBy() {
        return placedBy;
    }

    public List<OrderLine> getLines() {
        return Collections.unmodifiableList(lines);
    }

    @Override
    public String toString() {
        return "Order " + orderId;
    }
}
