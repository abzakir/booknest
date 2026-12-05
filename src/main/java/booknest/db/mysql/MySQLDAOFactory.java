package booknest.db.mysql;

import booknest.bl.exception.DataAccessException;
import booknest.db.DAOFactory;
import booknest.db.DBConnection;
import booknest.db.dao.AcquisitionOrderDAO;
import booknest.db.dao.AuditDAO;
import booknest.db.dao.BookCopyDAO;
import booknest.db.dao.CategoryDAO;
import booknest.db.dao.ChargeDAO;
import booknest.db.dao.LoanDAO;
import booknest.db.dao.LossDamageReportDAO;
import booknest.db.dao.MemberDAO;
import booknest.db.dao.NotificationDAO;
import booknest.db.dao.PaymentDAO;
import booknest.db.dao.ReportDAO;
import booknest.db.dao.ReservationDAO;
import booknest.db.dao.SearchRecordDAO;
import booknest.db.dao.SettingDAO;
import booknest.db.dao.StaffDAO;
import booknest.db.dao.SupplierDAO;
import booknest.db.dao.TitleDAO;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Concrete factory for MySQL: creates one JDBC DAO per DAO interface
 * and controls transactions on the shared DBConnection.
 */
public final class MySQLDAOFactory extends DAOFactory {

    private static MySQLDAOFactory instance;

    private final MemberDAO memberDAO = new MySQLMemberDAO();
    private final CategoryDAO categoryDAO = new MySQLCategoryDAO();
    private final StaffDAO staffDAO = new MySQLStaffDAO();
    private final TitleDAO titleDAO = new MySQLTitleDAO();
    private final BookCopyDAO bookCopyDAO = new MySQLBookCopyDAO();
    private final LoanDAO loanDAO = new MySQLLoanDAO();
    private final ReservationDAO reservationDAO = new MySQLReservationDAO();
    private final ChargeDAO chargeDAO = new MySQLChargeDAO();
    private final PaymentDAO paymentDAO = new MySQLPaymentDAO();
    private final LossDamageReportDAO lossDamageReportDAO = new MySQLLossDamageReportDAO();
    private final SupplierDAO supplierDAO = new MySQLSupplierDAO();
    private final AcquisitionOrderDAO acquisitionOrderDAO = new MySQLAcquisitionOrderDAO();
    private final SearchRecordDAO searchRecordDAO = new MySQLSearchRecordDAO();
    private final ReportDAO reportDAO = new MySQLReportDAO();
    private final AuditDAO auditDAO = new MySQLAuditDAO();
    private final NotificationDAO notificationDAO = new MySQLNotificationDAO();
    private final SettingDAO settingDAO = new MySQLSettingDAO();

    private int transactionDepth;

    private MySQLDAOFactory() {
    }

    public static synchronized MySQLDAOFactory getInstance() {
        if (instance == null) {
            instance = new MySQLDAOFactory();
        }
        return instance;
    }

    @Override public MemberDAO getMemberDAO() { return memberDAO; }
    @Override public CategoryDAO getCategoryDAO() { return categoryDAO; }
    @Override public StaffDAO getStaffDAO() { return staffDAO; }
    @Override public TitleDAO getTitleDAO() { return titleDAO; }
    @Override public BookCopyDAO getBookCopyDAO() { return bookCopyDAO; }
    @Override public LoanDAO getLoanDAO() { return loanDAO; }
    @Override public ReservationDAO getReservationDAO() { return reservationDAO; }
    @Override public ChargeDAO getChargeDAO() { return chargeDAO; }
    @Override public PaymentDAO getPaymentDAO() { return paymentDAO; }
    @Override public LossDamageReportDAO getLossDamageReportDAO() { return lossDamageReportDAO; }
    @Override public SupplierDAO getSupplierDAO() { return supplierDAO; }
    @Override public AcquisitionOrderDAO getAcquisitionOrderDAO() { return acquisitionOrderDAO; }
    @Override public SearchRecordDAO getSearchRecordDAO() { return searchRecordDAO; }
    @Override public ReportDAO getReportDAO() { return reportDAO; }
    @Override public AuditDAO getAuditDAO() { return auditDAO; }
    @Override public NotificationDAO getNotificationDAO() { return notificationDAO; }
    @Override public SettingDAO getSettingDAO() { return settingDAO; }

    // ------------------------------------------------------------------ transactions

    @Override
    public synchronized void beginTransaction() {
        try {
            if (transactionDepth == 0) {
                DBConnection.getInstance().getConnection().setAutoCommit(false);
            }
            transactionDepth++;
        } catch (SQLException e) {
            throw new DataAccessException("Could not start a database transaction", e);
        }
    }

    @Override
    public synchronized void commit() {
        if (transactionDepth == 0) {
            return;
        }
        transactionDepth--;
        if (transactionDepth == 0) {
            try {
                Connection c = DBConnection.getInstance().getConnection();
                c.commit();
                c.setAutoCommit(true);
            } catch (SQLException e) {
                throw new DataAccessException("Could not save the changes (commit failed)", e);
            }
        }
    }

    @Override
    public synchronized void rollback() {
        if (transactionDepth == 0) {
            return;
        }
        transactionDepth = 0;
        try {
            Connection c = DBConnection.getInstance().getConnection();
            c.rollback();
            c.setAutoCommit(true);
        } catch (SQLException | DataAccessException e) {
            // the connection is gone; nothing was committed, so there is nothing to undo
        }
    }

    @Override
    public void ping() {
        DBConnection.getInstance().getConnection();
    }
}
