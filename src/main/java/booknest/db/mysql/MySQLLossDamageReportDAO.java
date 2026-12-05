package booknest.db.mysql;

import booknest.bl.domain.LossDamageReport;
import booknest.bl.domain.LossKind;
import booknest.bl.domain.Title;
import booknest.db.dao.LossDamageReportDAO;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** JDBC implementation of LossDamageReportDAO (table LOSS_DAMAGE_REPORT). */
public class MySQLLossDamageReportDAO extends MySQLBaseDAO implements LossDamageReportDAO {

    private static final String SELECT =
            "SELECT ldr.report_id, ldr.kind, ldr.damage_details, ldr.reported_on, ldr.verified, "
          + Rows.MEMBER_COLS + ", " + Rows.TITLE_COLS + ", " + Rows.COPY_COLS
          + " FROM LOSS_DAMAGE_REPORT ldr"
          + " JOIN MEMBER m ON m.membership_no = ldr.membership_no" + Rows.MEMBER_JOIN
          + " JOIN BOOK_COPY bc ON bc.accession_no = ldr.accession_no"
          + " JOIN TITLE t ON t.title_id = bc.title_id";

    @Override
    public void insert(LossDamageReport r) {
        String sql = "INSERT INTO LOSS_DAMAGE_REPORT (accession_no, membership_no, kind, damage_details, reported_on,"
                + " verified) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = prepareInsert(sql)) {
            ps.setString(1, r.getCopy().getAccessionNo());
            ps.setString(2, r.getMember().getMembershipNo());
            ps.setString(3, r.getKind().name());
            setNullableString(ps, 4, r.getDamageDetails());
            setDate(ps, 5, r.getReportedOn());
            ps.setBoolean(6, r.isVerified());
            ps.executeUpdate();
            r.assignId(generatedKey(ps));
        } catch (SQLException e) {
            throw fail("file the report", e);
        }
    }

    @Override
    public void update(LossDamageReport r) {
        try (PreparedStatement ps = conn().prepareStatement(
                "UPDATE LOSS_DAMAGE_REPORT SET verified = ? WHERE report_id = ?")) {
            ps.setBoolean(1, r.isVerified());
            ps.setInt(2, r.getReportId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw fail("verify the report", e);
        }
    }

    @Override
    public LossDamageReport findById(int reportId) {
        List<LossDamageReport> list = list("find report " + reportId, SELECT + " WHERE ldr.report_id = ?", reportId);
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public List<LossDamageReport> findUnverified() {
        return list("load open reports", SELECT + " WHERE ldr.verified = FALSE ORDER BY ldr.reported_on");
    }

    private List<LossDamageReport> list(String action, String sql, Object... params) {
        List<LossDamageReport> list = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Title title = Rows.title(rs);
                    list.add(new LossDamageReport(rs.getInt("report_id"), Rows.member(rs), Rows.copy(rs, title),
                            LossKind.valueOf(rs.getString("kind")), rs.getString("damage_details"),
                            date(rs, "reported_on"), rs.getBoolean("verified")));
                }
            }
            return list;
        } catch (SQLException e) {
            throw fail(action, e);
        }
    }
}
