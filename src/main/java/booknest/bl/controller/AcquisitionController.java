package booknest.bl.controller;

import booknest.bl.domain.AcquisitionOrder;
import booknest.bl.domain.BookCopy;
import booknest.bl.domain.BookSupplier;
import booknest.bl.domain.OrderLine;
import booknest.bl.domain.OrderStatus;
import booknest.bl.domain.Title;
import booknest.bl.exception.BusinessRuleException;
import booknest.bl.exception.ValidationException;
import booknest.bl.service.AcquisitionRegister;
import booknest.bl.service.LibraryContext;
import booknest.bl.service.Session;
import booknest.bl.service.TitleCatalogue;
import booknest.bl.service.TransactionScope;
import booknest.bl.service.Validator;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * UC-11 Process Book Acquisition (actor: Librarian). Follows SD-11.
 * GRASP: Controller.
 */
public class AcquisitionController {

    /** One row of reviewAcquisitionRequests: candidateTitles, demandCounts, copiesHeld (SSD UC-11). */
    public record Candidate(Title title, int demand, int copiesHeld, int copiesFree, int waiting, int onOrder,
                            double estimatedPrice) {
    }

    /** Response of selectTitles: estimatedCost, budgetRemaining (SSD UC-11). */
    public record CostEstimate(AcquisitionOrder order, double estimatedCost, double budgetRemaining, double shortfall) {
    }

    /** Response of confirmOrder: the stored order and the order text sent to the supplier. */
    public record OrderConfirmation(AcquisitionOrder order, String sentToSupplier) {
    }

    /** Response of recordDelivery: accessionNumbers, orderComplete (SSD UC-11). */
    public record Delivery(AcquisitionOrder order, List<String> accessionNumbers, boolean orderComplete) {
    }

    private final AcquisitionRegister orders;
    private final TitleCatalogue catalogue;

    private AcquisitionOrder order;

    public AcquisitionController() {
        this(LibraryContext.get().acquisitions(), LibraryContext.get().catalogue());
    }

    public AcquisitionController(AcquisitionRegister orders, TitleCatalogue catalogue) {
        this.orders = orders;
        this.catalogue = catalogue;
    }

    /** SSD event 1: reviewAcquisitionRequests(). SD-11 1.x */
    public List<Candidate> reviewAcquisitionRequests() {
        List<Candidate> rows = new ArrayList<>();
        for (Title t : orders.candidateTitles()) {                              // SD-11 1.2
            rows.add(new Candidate(t, orders.demandFor(t), t.copiesHeld(), t.copiesFree(), orders.waitingFor(t),
                    orders.copiesOnOrder(t), orders.estimatedPriceFor(t)));
        }
        return rows;
    }

    /** UC-11 step 1: the demand log - books members searched for (or requested) that the library lacks. */
    public Map<String, Integer> unmetRequests() {
        return orders.unmetSearches();
    }

    /** SSD event 2: selectTitles(titleIds, copies). SD-11 2.x */
    public CostEstimate selectTitles(List<Integer> titleIds, List<Integer> copies)
            throws ValidationException, BusinessRuleException {
        if (titleIds == null || titleIds.isEmpty()) {
            throw new ValidationException("Tick at least one title to order.");
        }
        if (copies == null || copies.size() != titleIds.size()) {
            throw new ValidationException("Give the number of copies for every ticked title.");
        }
        AcquisitionOrder o = orders.newOrder(Session.getStaff(), LocalDate.now());         // SD-11 2.1 create
        for (int i = 0; i < titleIds.size(); i++) {                                         // loop [each selected title]
            int n = Validator.quantity("Copies", copies.get(i));
            Title t = catalogue.findTitle(titleIds.get(i));
            o.addLine(t, n, orders.estimatedPriceFor(t));                                   // SD-11 2.2 create
        }
        double cost = o.totalCommitted();                                                   // SD-11 2.3
        double remaining = orders.budgetRemaining();
        order = o;
        return new CostEstimate(o, cost, remaining, Math.max(0, Math.round((cost - remaining) * 100) / 100.0));
    }

    /** SSD event 3: confirmOrder(supplierId). SD-11 3.x */
    public OrderConfirmation confirmOrder(int supplierId) throws BusinessRuleException {
        if (order == null) {
            throw new BusinessRuleException("Select the titles to order first.");
        }
        BookSupplier supplier = orders.findSupplier(supplierId);
        double remaining = orders.budgetRemaining();
        double cost = order.totalCommitted();
        if (cost > remaining) {                                                             // UC-11 ext 1a
            throw new BusinessRuleException(String.format("The order costs Rs %,.2f but only Rs %,.2f of the budget "
                    + "is left (short by Rs %,.2f). Reduce the copies or ask the Administrator to approve it.",
                    cost, remaining, cost - remaining));
        }
        order.place(supplier);
        try (TransactionScope tx = TransactionScope.begin()) {
            orders.save(order);                                                             // SD-11 3.1
            tx.commit();
        }
        String text = supplier.sendOrder(order.getOrderId(), order.getLines());            // SD-11 3.2
        AcquisitionOrder placed = order;
        order = null;
        return new OrderConfirmation(placed, text);
    }

    /** Keep the selection as a DRAFT order (it can be deleted or confirmed later). */
    public AcquisitionOrder saveDraft() throws BusinessRuleException {
        if (order == null) {
            throw new BusinessRuleException("Select the titles to order first.");
        }
        if (order.getOrderId() == 0) {
            orders.save(order);
        }
        AcquisitionOrder draft = order;
        order = null;
        return draft;
    }

    /** Re-open a stored draft so confirmOrder(supplierId) can place it. */
    public CostEstimate openDraft(int orderId) throws BusinessRuleException {
        AcquisitionOrder o = orders.findOrder(orderId);
        if (!o.isDraft()) {
            throw new BusinessRuleException("Order " + orderId + " is " + o.getStatus() + ", not a draft.");
        }
        order = o;
        double cost = o.totalCommitted();
        double remaining = orders.budgetRemaining();
        return new CostEstimate(o, cost, remaining, Math.max(0, cost - remaining));
    }

    /** DELETE a draft order (its ORDER_LINE rows are deleted by ON DELETE CASCADE). */
    public void deleteDraft(int orderId) throws BusinessRuleException {
        AcquisitionOrder o = orders.findOrder(orderId);
        orders.delete(o);
        if (order != null && order.getOrderId() == orderId) {
            order = null;
        }
    }

    /** SSD event 4: recordDelivery(orderId, copies). copies = title id -> copies delivered now. SD-11 4.x */
    public Delivery recordDelivery(int orderId, Map<Integer, Integer> copies)
            throws ValidationException, BusinessRuleException {
        AcquisitionOrder o = orders.findOrder(orderId);                                     // SD-11 4.1
        if (o.getStatus() != OrderStatus.PLACED && o.getStatus() != OrderStatus.PARTIAL) {
            throw new BusinessRuleException("Order " + orderId + " is " + o.getStatus() + "; nothing is expected for it.");
        }
        int total = 0;
        for (Integer n : copies.values()) {
            if (n == null || n < 0) {
                throw new ValidationException("Copies delivered cannot be negative.");
            }
            total += n;
        }
        if (total < 1) {
            throw new ValidationException("Enter how many copies arrived for at least one title.");
        }
        List<String> accessionNumbers = new ArrayList<>();
        try (TransactionScope tx = TransactionScope.begin()) {
            for (OrderLine ln : o.getLines()) {                                             // loop [each copy delivered]
                int n = copies.getOrDefault(ln.getTitle().getTitleId(), 0);
                if (n == 0) {
                    continue;
                }
                o.receive(ln, n);                                                           // SD-11 4.2 (ext 1b partial)
                Title t = catalogue.findTitle(ln.getTitle().getTitleId());
                String shelf = shelfFor(t);
                for (int i = 0; i < n; i++) {
                    BookCopy cp = catalogue.addCopy(t, shelf);                              // SD-11 4.3 create
                    accessionNumbers.add(cp.getAccessionNo());
                }
            }
            orders.save(o);
            tx.commit();
        } catch (IllegalArgumentException e) {
            throw new ValidationException(e.getMessage());
        }
        boolean complete = o.isComplete();                                                  // SD-11 4.4
        return new Delivery(o, accessionNumbers, complete);
    }

    private static String shelfFor(Title t) {
        for (BookCopy cp : t.getCopies()) {
            return cp.getShelfLocation();
        }
        return "NEW-ARRIVALS";
    }

    public List<AcquisitionOrder> allOrders() {
        return orders.allOrders();
    }

    public List<BookSupplier> suppliers() {
        return orders.suppliers();
    }

    public double budget() {
        return orders.budget();
    }

    public double budgetRemaining() {
        return orders.budgetRemaining();
    }
}
