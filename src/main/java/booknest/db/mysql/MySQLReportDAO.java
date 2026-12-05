package booknest.db.mysql;

import booknest.bl.domain.LibraryReport;
import booknest.db.dao.ReportDAO;

import java.sql.PreparedStatement;
import java.sql.SQLException;

/** JDBC implementation of ReportDAO (table LIBRARY_REPORT). */
public class MySQLReportDAO extends MySQLBaseDAO implements ReportDAO {

    @Override
    public void insert(LibraryReport r) {
        String sql = "INSERT INTO LIBRARY_REPORT (report_type, period_from, period_to, generated_on, generated_by)"
                + " VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = prepareInsert(sql)) {
            ps.setString(1, r.getReportType().name());
            setDate(ps, 2, r.getPeriodFrom());
            setDate(ps, 3, r.getPeriodTo());
            setTimestamp(ps, 4, r.getGeneratedOn());
            ps.setString(5, r.getGeneratedBy().getStaffId());
            ps.executeUpdate();
            r.assignId(generatedKey(ps));
        } catch (SQLException e) {
            throw fail("record the report", e);
        }
    }

    @Override
    public int countAll() {
        return count("count reports", "SELECT COUNT(*) FROM LIBRARY_REPORT");
    }
}
