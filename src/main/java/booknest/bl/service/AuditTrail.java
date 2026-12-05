package booknest.bl.service;

import booknest.bl.domain.Staff;
import booknest.db.dao.AuditDAO;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Records who did what to which record, and when.
 * GRASP: Pure Fabrication and High Cohesion - its only job is recording actions.
 */
public class AuditTrail {

    /** One line of the audit log (class diagram: entries : List&lt;Entry&gt;). */
    public static final class Entry {
        private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");

        private int entryId;
        private final String staffId;
        private final String action;
        private final String target;
        private final LocalDateTime loggedAt;

        public Entry(int entryId, String staffId, String action, String target, LocalDateTime loggedAt) {
            this.entryId = entryId;
            this.staffId = staffId;
            this.action = action;
            this.target = target.length() > 200 ? target.substring(0, 200) : target;
            this.loggedAt = loggedAt;
        }

        public void assignId(int id) {
            this.entryId = id;
        }

        public int getEntryId() {
            return entryId;
        }

        public String getStaffId() {
            return staffId;
        }

        public String getAction() {
            return action;
        }

        public String getTarget() {
            return target;
        }

        public LocalDateTime getLoggedAt() {
            return loggedAt;
        }

        public String getWhen() {
            return FMT.format(loggedAt);
        }

        public String getWho() {
            return staffId == null ? "member" : staffId;
        }
    }

    private final List<Entry> entries = new ArrayList<>();
    private final AuditDAO auditDAO;

    public AuditTrail(AuditDAO auditDAO) {
        this.auditDAO = auditDAO;
    }

    /** Class diagram: + record(staff, action, target). staff is null when a member acted. */
    public Entry record(Staff staff, String action, Object target) {
        Entry entry = new Entry(0, staff == null ? null : staff.getStaffId(), action,
                String.valueOf(target), LocalDateTime.now());
        auditDAO.insert(entry);
        entries.add(entry);
        return entry;
    }

    /** UC-10 "changeHistory" of a member, newest first. */
    public List<Entry> historyOf(String targetText) {
        return auditDAO.findByTarget(targetText, 20);
    }

    public List<Entry> recent(int limit) {
        return auditDAO.findRecent(limit);
    }

    /** Entries recorded by this session. */
    public List<Entry> getEntries() {
        return Collections.unmodifiableList(entries);
    }
}
