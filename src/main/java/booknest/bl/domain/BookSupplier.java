package booknest.bl.domain;

import java.util.List;
import java.util.Objects;

/** The vendor who delivers ordered copies with an invoice. */
public class BookSupplier {

    private final int supplierId;
    private final String name;
    private final String contact;

    public BookSupplier(int supplierId, String name, String contact) {
        this.supplierId = supplierId;
        this.name = Objects.requireNonNull(name);
        this.contact = contact;
    }

    /**
     * SD-11 3.2 sendOrder(orderId, lines). The supplier is outside the system, so the
     * order is "sent" by producing the order text the Librarian emails or prints.
     */
    public String sendOrder(int orderId, List<OrderLine> lines) {
        StringBuilder sb = new StringBuilder();
        sb.append("PURCHASE ORDER #").append(orderId).append(" to ").append(name).append('\n');
        sb.append("Contact: ").append(contact == null ? "-" : contact).append('\n');
        for (OrderLine line : lines) {
            sb.append(String.format("  %-45s ISBN %-13s x%d @ Rs %.2f%n",
                    line.getTitle().getName(), line.getTitle().getIsbn(),
                    line.getCopiesOrdered(), line.getEstimatedPrice()));
        }
        return sb.toString();
    }

    public int getSupplierId() {
        return supplierId;
    }

    public String getName() {
        return name;
    }

    public String getContact() {
        return contact;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof BookSupplier other && supplierId == other.supplierId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(supplierId);
    }

    @Override
    public String toString() {
        return name;
    }
}
