package booknest.db.dao;

import booknest.bl.domain.LossDamageReport;

import java.util.List;

/** Table LOSS_DAMAGE_REPORT. */
public interface LossDamageReportDAO {

    void insert(LossDamageReport report);

    void update(LossDamageReport report);

    LossDamageReport findById(int reportId);

    List<LossDamageReport> findUnverified();
}
