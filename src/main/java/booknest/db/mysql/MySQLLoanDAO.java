package booknest.db.mysql;

import booknest.bl.domain.BookCopy;
import booknest.bl.domain.Loan;
import booknest.bl.domain.Member;
import booknest.bl.domain.Title;
import booknest.db.dao.LoanDAO;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** JDBC implementation of LoanDAO (table LOAN). */
public class MySQLLoanDAO extends MySQLBaseDAO implements LoanDAO {

    @Override
    public void insert(Loan loan) {
        String sql = "INSERT INTO LOAN (membership_no, accession_no, issued_by, issued_on, due_date, returned_on,"
                + " renewal_count) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = prepareInsert(sql)) {
            ps.setString(1, loan.getMember().getMembershipNo());
            ps.setString(2, loan.getCopy().getAccessionNo());
            setNullableString(ps, 3, loan.getIssuedBy() == null ? null : loan.getIssuedBy().getStaffId());
            setDate(ps, 4, loan.getIssuedOn());
            setDate(ps, 5, loan.getDueDate());
            setDate(ps, 6, loan.getReturnedOn());
            ps.setInt(7, loan.getRenewalCount());
            ps.executeUpdate();
            loan.assignId(generatedKey(ps));
        } catch (SQLException e) {
            throw fail("record the loan", e);
        }
    }

    @Override
    public void update(Loan loan) {
        String sql = "UPDATE LOAN SET due_date = ?, returned_on = ?, renewal_count = ? WHERE loan_id = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            setDate(ps, 1, loan.getDueDate());
            setDate(ps, 2, loan.getReturnedOn());
            ps.setInt(3, loan.getRenewalCount());
            ps.setInt(4, loan.getLoanId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw fail("update loan " + loan.getLoanId(), e);
        }
    }

    @Override
    public List<Loan> findActiveByMember(Member member) {
        String sql = Rows.LOAN_SELECT + " WHERE l.membership_no = ? AND l.returned_on IS NULL ORDER BY l.due_date";
        List<Loan> list = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, member.getMembershipNo());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(Rows.loan(rs, member, null));
                }
            }
            return list;
        } catch (SQLException e) {
            throw fail("load the member's loans", e);
        }
    }

    @Override
    public Loan findActiveByCopy(BookCopy copy) {
        String sql = Rows.LOAN_SELECT + " WHERE l.accession_no = ? AND l.returned_on IS NULL";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, copy.getAccessionNo());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Rows.loan(rs, null, copy) : null;
            }
        } catch (SQLException e) {
            throw fail("find the loan of " + copy.getAccessionNo(), e);
        }
    }

    @Override
    public List<Loan> findActiveByTitle(Title title) {
        String sql = Rows.LOAN_SELECT + " WHERE bc.title_id = ? AND l.returned_on IS NULL ORDER BY l.due_date";
        return list("load open loans of the title", sql, title.getTitleId());
    }

    @Override
    public List<Loan> findIssuedBetween(LocalDate from, LocalDate to) {
        String sql = Rows.LOAN_SELECT + " WHERE l.issued_on BETWEEN ? AND ? ORDER BY l.issued_on";
        return list("load loans for the period", sql, java.sql.Date.valueOf(from), java.sql.Date.valueOf(to));
    }

    @Override
    public List<Loan> findOverdue(LocalDate today) {
        String sql = Rows.LOAN_SELECT + " WHERE l.returned_on IS NULL AND l.due_date < ? ORDER BY l.due_date";
        return list("load overdue loans", sql, java.sql.Date.valueOf(today));
    }

    private List<Loan> list(String action, String sql, Object... params) {
        List<Loan> list = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(Rows.loan(rs, null, null));
                }
            }
            return list;
        } catch (SQLException e) {
            throw fail(action, e);
        }
    }

    @Override
    public int countByCopy(String accessionNo) {
        return count("check the loan history", "SELECT COUNT(*) FROM LOAN WHERE accession_no = ?", accessionNo);
    }

    @Override
    public int countActive() {
        return count("count loans", "SELECT COUNT(*) FROM LOAN WHERE returned_on IS NULL");
    }

    @Override
    public LocalDate findEarliestIssueDate() {
        try (PreparedStatement ps = conn().prepareStatement("SELECT MIN(issued_on) AS earliest FROM LOAN");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? date(rs, "earliest") : null;
        } catch (SQLException e) {
            throw fail("find the earliest loan", e);
        }
    }

    @Override
    public Map<Integer, Integer> countLoansByTitleSince(LocalDate since) {
        String sql = "SELECT bc.title_id, COUNT(*) FROM LOAN l JOIN BOOK_COPY bc ON bc.accession_no = l.accession_no"
                + " WHERE l.issued_on >= ? GROUP BY bc.title_id";
        Map<Integer, Integer> map = new LinkedHashMap<>();
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            setDate(ps, 1, since);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(rs.getInt(1), rs.getInt(2));
                }
            }
            return map;
        } catch (SQLException e) {
            throw fail("count loans per title", e);
        }
    }

    @Override
    public List<Integer> findTitleIdsBorrowedBy(String membershipNo) {
        String sql = "SELECT DISTINCT bc.title_id FROM LOAN l JOIN BOOK_COPY bc ON bc.accession_no = l.accession_no"
                + " WHERE l.membership_no = ?";
        List<Integer> ids = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, membershipNo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt(1));
                }
            }
            return ids;
        } catch (SQLException e) {
            throw fail("read the member's borrowing history", e);
        }
    }

    @Override
    public Map<Integer, Integer> countLoansByTitleForCategory(int categoryId, LocalDate since) {
        String sql = "SELECT bc.title_id, COUNT(*) FROM LOAN l"
                + " JOIN BOOK_COPY bc ON bc.accession_no = l.accession_no"
                + " JOIN MEMBER m ON m.membership_no = l.membership_no"
                + " WHERE m.category_id = ? AND l.issued_on >= ? GROUP BY bc.title_id";
        Map<Integer, Integer> map = new LinkedHashMap<>();
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            setDate(ps, 2, since);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(rs.getInt(1), rs.getInt(2));
                }
            }
            return map;
        } catch (SQLException e) {
            throw fail("count loans per title for the category", e);
        }
    }
}
