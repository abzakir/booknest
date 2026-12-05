package booknest.db;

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
import booknest.db.mysql.MySQLDAOFactory;

/**
 * GoF: Abstract Factory / Factory Method - getDAOFactory(DBType) returns the factory of one
 * vendor, and that factory creates every DAO of that vendor.
 * GRASP: Protected Variations - the business layer only sees this class and the DAO
 * interfaces, so switching MySQL to Oracle XE changes nothing in bl or ui.
 * (Same idea as the lecture's PersistenceFactory choosing a PersistenceHandler.)
 */
public abstract class DAOFactory {

    /** The vendor this build uses. */
    public static final DBType DEFAULT_TYPE = DBType.MYSQL;

    public static DAOFactory getDAOFactory(DBType type) {
        switch (type) {
            case MYSQL:
                return MySQLDAOFactory.getInstance();
            case ORACLE:
                throw new UnsupportedOperationException(
                        "Oracle XE DAOs are not part of this build. Add an OracleDAOFactory here to support it.");
            default:
                throw new IllegalArgumentException("Unknown database type " + type);
        }
    }

    public static DAOFactory getDAOFactory() {
        return getDAOFactory(DEFAULT_TYPE);
    }

    public abstract MemberDAO getMemberDAO();

    public abstract CategoryDAO getCategoryDAO();

    public abstract StaffDAO getStaffDAO();

    public abstract TitleDAO getTitleDAO();

    public abstract BookCopyDAO getBookCopyDAO();

    public abstract LoanDAO getLoanDAO();

    public abstract ReservationDAO getReservationDAO();

    public abstract ChargeDAO getChargeDAO();

    public abstract PaymentDAO getPaymentDAO();

    public abstract LossDamageReportDAO getLossDamageReportDAO();

    public abstract SupplierDAO getSupplierDAO();

    public abstract AcquisitionOrderDAO getAcquisitionOrderDAO();

    public abstract SearchRecordDAO getSearchRecordDAO();

    public abstract ReportDAO getReportDAO();

    public abstract AuditDAO getAuditDAO();

    public abstract NotificationDAO getNotificationDAO();

    public abstract SettingDAO getSettingDAO();

    // ------------------------------------------------------------------ transactions

    /** setAutoCommit(false) on the shared connection. Calls may nest; only the outer one commits. */
    public abstract void beginTransaction();

    public abstract void commit();

    public abstract void rollback();

    /** Quick check used by the login screen ("Cannot connect to database"). */
    public abstract void ping();
}
