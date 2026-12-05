package booknest.db.dao;

import booknest.bl.service.AuditTrail;

import java.util.List;

/** Table AUDIT_ENTRY. */
public interface AuditDAO {

    void insert(AuditTrail.Entry entry);

    /** Entries whose target contains the text, newest first (UC-10 change history). */
    List<AuditTrail.Entry> findByTarget(String targetText, int limit);

    List<AuditTrail.Entry> findRecent(int limit);
}
