package booknest.db.dao;

import booknest.bl.domain.LibraryReport;

/** Table LIBRARY_REPORT: records who produced which report for which period (UC-12 step 9). */
public interface ReportDAO {

    void insert(LibraryReport report);

    int countAll();
}
