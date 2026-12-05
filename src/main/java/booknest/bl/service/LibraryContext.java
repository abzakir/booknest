package booknest.bl.service;

import booknest.bl.domain.Member;
import booknest.bl.exception.BusinessRuleException;
import booknest.bl.external.CardPaymentGateway;
import booknest.bl.external.Notifier;
import booknest.bl.external.NotifierFactory;
import booknest.bl.external.PaymentGateway;
import booknest.bl.external.SimulatedCardProcessor;
import booknest.db.DAOFactory;

/**
 * Builds one shared instance of every registry, policy and adapter and hands them to the
 * controllers (so every screen sees the same ReservationQueue observers, FinePolicy strategy...).
 * Dependencies are passed in as interfaces (DAOFactory, DAO interfaces, Notifier, PaymentGateway):
 * GRASP Low Coupling. Only this class knows which concrete classes are used.
 */
public final class LibraryContext {

    private static LibraryContext instance;

    private final DAOFactory daos;
    private final LibrarySettings settings;
    private final MemberRegistry members;
    private final TitleCatalogue catalogue;
    private final LoanRegister loans;
    private final ReservationQueue queue;
    private final AccountLedger ledger;
    private final AcquisitionRegister acquisitions;
    private final LoanPolicy loanPolicy;
    private final FinePolicy finePolicy;
    private final ReportGenerator reports;
    private final RecommendationEngine recommender;
    private final AuditTrail audit;
    private final AuthService auth;
    private final PaymentGateway gateway;
    private Notifier notifier;

    private LibraryContext(DAOFactory daos) {
        this.daos = daos;
        this.settings = new LibrarySettings(daos.getSettingDAO());
        this.members = new MemberRegistry(daos.getMemberDAO(), daos.getCategoryDAO(), daos.getLoanDAO(),
                daos.getChargeDAO(), daos.getReservationDAO());
        this.catalogue = new TitleCatalogue(daos.getTitleDAO(), daos.getBookCopyDAO(), daos.getSearchRecordDAO(),
                daos.getLossDamageReportDAO());
        this.loans = new LoanRegister(daos.getLoanDAO());
        this.queue = new ReservationQueue(daos.getReservationDAO());
        this.ledger = new AccountLedger(daos.getChargeDAO(), daos.getPaymentDAO(), settings);
        this.acquisitions = new AcquisitionRegister(daos.getAcquisitionOrderDAO(), daos.getSupplierDAO(),
                daos.getSearchRecordDAO(), catalogue, loans, queue, settings);
        this.loanPolicy = new LoanPolicy(settings);
        this.finePolicy = new FinePolicy(settings);
        this.reports = new ReportGenerator(loans, ledger, acquisitions, catalogue, queue, members,
                daos.getReportDAO());
        this.recommender = new RecommendationEngine(catalogue, loans);
        this.audit = new AuditTrail(daos.getAuditDAO());
        this.auth = new AuthService(daos.getStaffDAO(), daos.getMemberDAO(), members);
        this.gateway = new CardPaymentGateway("BOOKNEST-LIB-001", new SimulatedCardProcessor());
        this.notifier = NotifierFactory.create(settings.notifyChannel(), daos.getNotificationDAO());
        queue.addObserver(notifier);                       // GoF Observer: the notifier hears about holds
    }

    /** Created on first use (after the database is reachable). */
    public static synchronized LibraryContext get() {
        if (instance == null) {
            instance = new LibraryContext(DAOFactory.getDAOFactory());
        }
        return instance;
    }

    /** Quick database check for the login screen. */
    public static void checkDatabase() {
        DAOFactory.getDAOFactory().ping();
    }

    /** The logged-in member, freshly loaded with loans, charges and reservations. */
    public Member currentMember() throws BusinessRuleException {
        Member m = Session.getMember();
        if (m == null) {
            throw new BusinessRuleException("Please log in as a member first.");
        }
        Member fresh = members.findByMembershipNo(m.getMembershipNo());
        Session.startMember(fresh);
        return fresh;
    }

    /** The Administrator changed NOTIFY_CHANNEL: swap the Notifier (and the observer). */
    public synchronized void switchNotifier(String channel) {
        queue.removeObserver(notifier);
        notifier = NotifierFactory.create(channel, daos.getNotificationDAO());
        queue.addObserver(notifier);
    }

    public DAOFactory daos() { return daos; }
    public LibrarySettings settings() { return settings; }
    public MemberRegistry members() { return members; }
    public TitleCatalogue catalogue() { return catalogue; }
    public LoanRegister loans() { return loans; }
    public ReservationQueue queue() { return queue; }
    public AccountLedger ledger() { return ledger; }
    public AcquisitionRegister acquisitions() { return acquisitions; }
    public LoanPolicy loanPolicy() { return loanPolicy; }
    public FinePolicy finePolicy() { return finePolicy; }
    public ReportGenerator reports() { return reports; }
    public RecommendationEngine recommender() { return recommender; }
    public AuditTrail audit() { return audit; }
    public AuthService auth() { return auth; }
    public PaymentGateway gateway() { return gateway; }
    public Notifier notifier() { return notifier; }
}
