package booknest.bl.domain;

import java.util.Objects;

/**
 * Library employee whose identity is recorded against every change.
 * OOP: Abstraction - abstract class with the abstract method getRole().
 * OOP: Inheritance - Librarian and LibraryAdministrator extend it.
 */
public abstract class Staff {

    private final String staffId;
    private String fullName;
    private String email;

    protected Staff(String staffId, String fullName, String email) {
        if (staffId == null || staffId.isBlank()) {
            throw new IllegalArgumentException("Staff id is required");
        }
        this.staffId = staffId;
        setFullName(fullName);
        this.email = email;
    }

    public String getStaffId() {
        return staffId;
    }

    /** Class diagram: + getName() : String */
    public String getName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public final void setFullName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Staff name is required");
        }
        this.fullName = fullName.trim();
    }

    /** Class diagram: + getRole() : String {abstract}. Stored in STAFF.role. */
    public abstract String getRole();

    /** Text shown in the dashboard header. Each subclass answers differently (polymorphism). */
    public abstract String describeDuty();

    @Override
    public boolean equals(Object o) {
        return o instanceof Staff other && staffId.equals(other.staffId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(staffId);
    }

    @Override
    public String toString() {
        return staffId + " " + fullName;
    }
}
