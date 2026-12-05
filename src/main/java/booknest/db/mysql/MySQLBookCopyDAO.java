package booknest.db.mysql;

import booknest.bl.domain.BookCopy;
import booknest.bl.domain.CopyStatus;
import booknest.bl.domain.Loan;
import booknest.bl.domain.Member;
import booknest.bl.domain.MemberStatus;
import booknest.bl.domain.Title;
import booknest.db.dao.BookCopyDAO;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC implementation of BookCopyDAO (table BOOK_COPY).
 * A copy that is out is returned with its open loan (borrower and due date), which
 * Title.earliestReturnDate() and the "copy already issued" message (UC-4 ext 1b) need.
 */
public class MySQLBookCopyDAO extends MySQLBaseDAO implements BookCopyDAO {

    private static final String SELECT =
            "SELECT " + Rows.TITLE_COLS + ", " + Rows.COPY_COLS + ", "
          + "cl.loan_id AS cl_id, cl.issued_on AS cl_issued, cl.due_date AS cl_due, cl.renewal_count AS cl_renew, "
          + "cm.membership_no AS cm_no, cm.full_name AS cm_name, cm.institutional_id AS cm_inst, "
          + "cm.email AS cm_email, cm.status AS cm_status "
          + "FROM BOOK_COPY bc JOIN TITLE t ON t.title_id = bc.title_id "
          + "LEFT JOIN LOAN cl ON cl.accession_no = bc.accession_no AND cl.returned_on IS NULL "
          + "LEFT JOIN MEMBER cm ON cm.membership_no = cl.membership_no";

    @Override
    public BookCopy findByAccessionNo(String accessionNo) {
        try (PreparedStatement ps = conn().prepareStatement(SELECT + " WHERE bc.accession_no = ?")) {
            ps.setString(1, accessionNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs, Rows.title(rs)) : null;
            }
        } catch (SQLException e) {
            throw fail("find copy " + accessionNo, e);
        }
    }

    @Override
    public List<BookCopy> findByTitle(Title title) {
        List<BookCopy> list = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(SELECT + " WHERE bc.title_id = ? ORDER BY bc.accession_no")) {
            ps.setInt(1, title.getTitleId());
            try (ResultSet rs = ps.executeQuery()) {
                title.clearCopies();
                while (rs.next()) {
                    BookCopy copy = map(rs, title);
                    title.attachCopy(copy);
                    list.add(copy);
                }
            }
            return list;
        } catch (SQLException e) {
            throw fail("load the copies of " + title.getName(), e);
        }
    }

    private BookCopy map(ResultSet rs, Title title) throws SQLException {
        BookCopy copy = Rows.copy(rs, title);
        int loanId = rs.getInt("cl_id");
        if (!rs.wasNull()) {
            Member borrower = new Member(rs.getString("cm_no"), rs.getString("cm_name"), rs.getString("cm_inst"),
                    rs.getString("cm_email"), MemberStatus.valueOf(rs.getString("cm_status")),
                    null, null, true, null, null);
            Loan loan = new Loan(loanId, borrower, copy, Rows.date(rs, "cl_issued"), Rows.date(rs, "cl_due"),
                    null, rs.getInt("cl_renew"), null);
            copy.setCurrentLoan(loan);
        }
        return copy;
    }

    @Override
    public void insert(BookCopy copy) {
        String sql = "INSERT INTO BOOK_COPY (accession_no, title_id, shelf_location, status, copy_condition, acquired_on)"
                + " VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, copy.getAccessionNo());
            ps.setInt(2, copy.getTitle().getTitleId());
            ps.setString(3, copy.getShelfLocation());
            ps.setString(4, copy.getStatus().name());
            ps.setString(5, copy.getCondition());
            setDate(ps, 6, copy.getAcquiredOn());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw fail("add the copy", e);
        }
    }

    @Override
    public void update(BookCopy copy) {
        String sql = "UPDATE BOOK_COPY SET shelf_location = ?, status = ?, copy_condition = ? WHERE accession_no = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, copy.getShelfLocation());
            ps.setString(2, copy.getStatus().name());
            ps.setString(3, copy.getCondition());
            ps.setString(4, copy.getAccessionNo());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw fail("update copy " + copy.getAccessionNo(), e);
        }
    }

    @Override
    public void delete(String accessionNo) {
        try (PreparedStatement ps = conn().prepareStatement("DELETE FROM BOOK_COPY WHERE accession_no = ?")) {
            ps.setString(1, accessionNo);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw fail("delete copy " + accessionNo, e);
        }
    }

    @Override
    public String nextAccessionNo() {
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING(accession_no, 5) AS UNSIGNED)), 0)"
                + " FROM BOOK_COPY WHERE accession_no LIKE 'ACC-%'";
        try (PreparedStatement ps = conn().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int last = rs.next() ? rs.getInt(1) : 0;
            return String.format("ACC-%05d", last + 1);
        } catch (SQLException e) {
            throw fail("create an accession number", e);
        }
    }

    @Override
    public int countByStatus(CopyStatus status) {
        return count("count copies", "SELECT COUNT(*) FROM BOOK_COPY WHERE status = ?", status.name());
    }

    @Override
    public int countAll() {
        return count("count copies", "SELECT COUNT(*) FROM BOOK_COPY");
    }
}
