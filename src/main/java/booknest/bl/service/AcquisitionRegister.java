package booknest.bl.service;

import booknest.bl.domain.AcquisitionOrder;
import booknest.bl.domain.BookSupplier;
import booknest.bl.domain.OrderLine;
import booknest.bl.domain.OrderStatus;
import booknest.bl.domain.Staff;
import booknest.bl.domain.Title;
import booknest.bl.exception.BusinessRuleException;
import booknest.db.dao.AcquisitionOrderDAO;
import booknest.db.dao.SearchRecordDAO;
import booknest.db.dao.SupplierDAO;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Keeps acquisition orders and works out which titles are in demand.
 * GRASP: Pure Fabrication. GRASP: Creator - the register records orders, so newOrder() creates them.
 */
public class AcquisitionRegister {

    /** Loans in the last 180 days count as demand. */
    public static final int DEMAND_WINDOW_DAYS = 180;
    public static final int MAX_CANDIDATES = 20;

    private final List<AcquisitionOrder> orders = new ArrayList<>();

    private final AcquisitionOrderDAO orderDAO;
    private final SupplierDAO supplierDAO;
    private final SearchRecordDAO searchRecordDAO;
    private final TitleCatalogue catalogue;
    private final LoanRegister loans;
    private final ReservationQueue queue;
    private final LibrarySettings settings;

    private Map<Integer, Integer> lastDemand = new HashMap<>();

    public AcquisitionRegister(AcquisitionOrderDAO orderDAO, SupplierDAO supplierDAO, SearchRecordDAO searchRecordDAO,
                               TitleCatalogue catalogue, LoanRegister loans, ReservationQueue queue,
                               LibrarySettings settings) {
        this.orderDAO = orderDAO;
        this.supplierDAO = supplierDAO;
        this.searchRecordDAO = searchRecordDAO;
        this.catalogue = catalogue;
        this.loans = loans;
        this.queue = queue;
        this.settings = settings;
    }

    /**
     * Class diagram: + candidateTitles() : List&lt;Title&gt;. SD-11 1.2.
     * Demand = 3 x members waiting + loans in the last 180 days. Titles in demand, or with
     * no free copy, are candidates; highest demand first.
     */
    public List<Title> candidateTitles() {
        Map<Integer, Integer> waiting = queue.waitingCounts();
        Map<Integer, Integer> recent = loans.loanCountsSince(LocalDate.now().minusDays(DEMAND_WINDOW_DAYS));
        Map<Integer, Integer> demand = new HashMap<>();
        List<Title> candidates = new ArrayList<>();
        for (Title t : catalogue.allTitles()) {
            int score = 3 * waiting.getOrDefault(t.getTitleId(), 0) + recent.getOrDefault(t.getTitleId(), 0);
            demand.put(t.getTitleId(), score);
            if (score > 0 || t.copiesFree() == 0) {
                candidates.add(t);
            }
        }
        candidates.sort(Comparator.comparingInt((Title t) -> demand.get(t.getTitleId())).reversed()
                .thenComparing(Title::getName));
        lastDemand = demand;
        return candidates.size() > MAX_CANDIDATES ? candidates.subList(0, MAX_CANDIDATES) : candidates;
    }

    /** The demandCounts returned with candidateTitles (title id -> demand). */
    public int demandFor(Title t) {
        return lastDemand.getOrDefault(t.getTitleId(), 0);
    }

    public int waitingFor(Title t) {
        return queue.queueLengthFor(t);
    }

    /** UC-2 extension 1a / UC-11 step 1: books members asked for that the library does not hold. */
    public Map<String, Integer> unmetSearches() {
        return searchRecordDAO.findUnmetSearches(10);
    }

    /** SD-11 2.1 create(librarian, today). GRASP: Creator. */
    public AcquisitionOrder newOrder(Staff librarian, LocalDate today) {
        return new AcquisitionOrder(librarian, today);
    }

    /** Class diagram: + findOrder(orderId) : AcquisitionOrder. SD-11 4.1 */
    public AcquisitionOrder findOrder(int orderId) throws BusinessRuleException {
        AcquisitionOrder o = orderDAO.findById(orderId);
        if (o == null) {
            throw new BusinessRuleException("There is no order number " + orderId + ".");
        }
        return o;
    }

    /** Class diagram: + save(order). SD-11 3.1: INSERT a new order, UPDATE a stored one. */
    public void save(AcquisitionOrder order) {
        if (order.getOrderId() == 0) {
            orderDAO.insert(order);
            orders.add(order);
        } else {
            orderDAO.update(order);
        }
    }

    /** DELETE a draft order (its lines go with it). */
    public void delete(AcquisitionOrder order) throws BusinessRuleException {
        if (!order.isDraft()) {
            throw new BusinessRuleException("Only a draft order can be deleted. Order " + order.getOrderId()
                    + " is " + order.getStatus() + ".");
        }
        orderDAO.delete(order.getOrderId());
        orders.remove(order);
    }

    public List<AcquisitionOrder> allOrders() {
        return orderDAO.findAll();
    }

    public List<BookSupplier> suppliers() {
        return supplierDAO.findAll();
    }

    public BookSupplier findSupplier(int supplierId) throws BusinessRuleException {
        BookSupplier s = supplierDAO.findById(supplierId);
        if (s == null) {
            throw new BusinessRuleException("Supplier " + supplierId + " does not exist.");
        }
        return s;
    }

    public double budget() {
        return settings.acquisitionBudget();
    }

    /** Budget left = budget minus the value of every placed order (UC-11 step 4). */
    public double budgetRemaining() {
        double used = 0;
        for (AcquisitionOrder o : orderDAO.findAll()) {
            if (o.getStatus() != OrderStatus.DRAFT && o.getStatus() != OrderStatus.CANCELLED) {
                used += o.totalCost();
            }
        }
        return Math.round((budget() - used) * 100) / 100.0;
    }

    /** Estimated unit price of a title: its replacement cost from the catalogue. */
    public double estimatedPriceFor(Title t) {
        return t.getReplacementCost();
    }

    /** Copies of the title already on open orders ("whether it is on order", SSD UC-11). */
    public int copiesOnOrder(Title t) {
        int count = 0;
        for (AcquisitionOrder o : orderDAO.findAll()) {
            if (o.getStatus() == OrderStatus.PLACED || o.getStatus() == OrderStatus.PARTIAL) {
                OrderLine line = o.lineFor(t.getTitleId());
                if (line != null) {
                    count += line.outstandingCopies();
                }
            }
        }
        return count;
    }
}
