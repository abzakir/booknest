package booknest.db.mysql;

import booknest.bl.domain.BookCopy;
import booknest.bl.domain.CopyStatus;
import booknest.bl.domain.Librarian;
import booknest.bl.domain.Loan;
import booknest.bl.domain.Member;
import booknest.bl.domain.MemberStatus;
import booknest.bl.domain.MembershipCategory;
import booknest.bl.domain.Staff;
import booknest.bl.domain.Title;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

/**
 * Column lists and row mappers shared by the MySQL DAOs, so a joined row is always
 * turned into domain objects the same way. Each column gets a unique alias.
 */
final class Rows {

    private Rows() {
    }

    // ------------------------------------------------------------------ column lists

    static final String CATEGORY_COLS =
            "c.category_id, c.name AS c_name, c.borrowing_limit, c.loan_period_days, c.deposit_amount, "
          + "c.max_renewals, c.max_reservations";

    static final String MEMBER_COLS =
            "m.membership_no AS m_no, m.full_name AS m_name, m.institutional_id AS m_inst, m.email AS m_email, "
          + "m.status AS m_status, m.registered_on AS m_reg_on, m.expiry_date AS m_expiry, "
          + "m.deposit_paid AS m_deposit, m.registered_by AS m_reg_by, "
          + "rs.full_name AS rs_name, rs.email AS rs_email, rs.counter_desk AS rs_desk, "
          + CATEGORY_COLS;

    /** MEMBER m joined with its category and the librarian who registered it. */
    static final String MEMBER_JOIN =
            " JOIN MEMBERSHIP_CATEGORY c ON c.category_id = m.category_id"
          + " LEFT JOIN STAFF rs ON rs.staff_id = m.registered_by";

    static final String TITLE_COLS =
            "t.title_id, t.isbn, t.name AS t_name, t.author, t.subject, t.course_code, t.publication_year, "
          + "t.replacement_cost, t.reference_only";

    static final String COPY_COLS =
            "bc.accession_no AS bc_acc, bc.shelf_location AS bc_shelf, bc.status AS bc_status, "
          + "bc.copy_condition AS bc_cond, bc.acquired_on AS bc_acq";

    static final String LOAN_COLS =
            "l.loan_id, l.issued_on, l.due_date, l.returned_on, l.renewal_count, l.issued_by, "
          + "ib.full_name AS ib_name, ib.email AS ib_email, ib.counter_desk AS ib_desk";

    /** LOAN l joined with member, category, copy, title and issuing librarian. */
    static final String LOAN_SELECT =
            "SELECT " + LOAN_COLS + ", " + MEMBER_COLS + ", " + TITLE_COLS + ", " + COPY_COLS
          + " FROM LOAN l"
          + " JOIN MEMBER m ON m.membership_no = l.membership_no"
          + MEMBER_JOIN
          + " JOIN BOOK_COPY bc ON bc.accession_no = l.accession_no"
          + " JOIN TITLE t ON t.title_id = bc.title_id"
          + " LEFT JOIN STAFF ib ON ib.staff_id = l.issued_by";

    // ------------------------------------------------------------------ mappers

    static MembershipCategory category(ResultSet rs) throws SQLException {
        return new MembershipCategory(
                rs.getInt("category_id"),
                rs.getString("c_name"),
                rs.getInt("borrowing_limit"),
                rs.getInt("loan_period_days"),
                rs.getDouble("deposit_amount"),
                rs.getInt("max_renewals"),
                rs.getInt("max_reservations"));
    }

    static Member member(ResultSet rs) throws SQLException {
        Librarian registeredBy = null;
        String regBy = rs.getString("m_reg_by");
        if (regBy != null) {
            String name = rs.getString("rs_name");
            registeredBy = new Librarian(regBy, name == null ? regBy : name, rs.getString("rs_email"),
                    rs.getString("rs_desk"));
        }
        return new Member(
                rs.getString("m_no"),
                rs.getString("m_name"),
                rs.getString("m_inst"),
                rs.getString("m_email"),
                MemberStatus.valueOf(rs.getString("m_status")),
                date(rs, "m_reg_on"),
                date(rs, "m_expiry"),
                rs.getBoolean("m_deposit"),
                category(rs),
                registeredBy);
    }

    static Title title(ResultSet rs) throws SQLException {
        int year = rs.getInt("publication_year");
        return new Title(
                rs.getInt("title_id"),
                rs.getString("isbn"),
                rs.getString("t_name"),
                rs.getString("author"),
                rs.getString("subject"),
                rs.getString("course_code"),
                rs.wasNull() ? 0 : year,
                rs.getDouble("replacement_cost"),
                rs.getBoolean("reference_only"));
    }

    static BookCopy copy(ResultSet rs, Title title) throws SQLException {
        return new BookCopy(
                rs.getString("bc_acc"),
                title,
                rs.getString("bc_shelf"),
                CopyStatus.valueOf(rs.getString("bc_status")),
                rs.getString("bc_cond"),
                date(rs, "bc_acq"));
    }

    /** The librarian who issued a loan (only id and name are needed). */
    static Staff issuer(ResultSet rs) throws SQLException {
        String id = rs.getString("issued_by");
        if (id == null) {
            return null;
        }
        String name = rs.getString("ib_name");
        return new Librarian(id, name == null ? id : name, rs.getString("ib_email"), rs.getString("ib_desk"));
    }

    /**
     * Builds a Loan from LOAN_SELECT. When member / copy are given they are reused
     * (so the loan joins the caller's object graph), otherwise they are mapped from the row.
     */
    static Loan loan(ResultSet rs, Member member, BookCopy copy) throws SQLException {
        Member m = member != null ? member : member(rs);
        BookCopy cp = copy != null ? copy : copy(rs, title(rs));
        Loan loan = new Loan(
                rs.getInt("loan_id"),
                m,
                cp,
                date(rs, "issued_on"),
                date(rs, "due_date"),
                date(rs, "returned_on"),
                rs.getInt("renewal_count"),
                issuer(rs));
        if (loan.isActive()) {
            cp.setCurrentLoan(loan);
        }
        return loan;
    }

    static LocalDate date(ResultSet rs, String column) throws SQLException {
        Date d = rs.getDate(column);
        return d == null ? null : d.toLocalDate();
    }
}
