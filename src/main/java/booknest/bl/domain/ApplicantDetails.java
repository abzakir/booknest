package booknest.bl.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * The "details" parameter of enterApplicantDetails(details, categoryId) (SSD UC-1).
 * Immutable value object; the deposit is added later by recordSecurityDeposit(amount).
 */
public final class ApplicantDetails {

    private final String fullName;
    private final String institutionalId;
    private final String email;
    private final String initialPassword;
    private final double depositAmount;

    public ApplicantDetails(String fullName, String institutionalId, String email, String initialPassword) {
        this(fullName, institutionalId, email, initialPassword, 0);
    }

    private ApplicantDetails(String fullName, String institutionalId, String email,
                             String initialPassword, double depositAmount) {
        this.fullName = trim(fullName);
        this.institutionalId = trim(institutionalId).toUpperCase();
        this.email = trim(email).toLowerCase();
        this.initialPassword = initialPassword == null ? "" : initialPassword;
        this.depositAmount = depositAmount;
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }

    /** Returns a copy that also carries the deposit received at the counter. */
    public ApplicantDetails withDeposit(double amount) {
        return new ApplicantDetails(fullName, institutionalId, email, initialPassword, amount);
    }

    /** UC-1 extension 1b: tells which required details are missing. */
    public List<String> missingFields() {
        List<String> missing = new ArrayList<>();
        if (fullName.isEmpty()) missing.add("full name");
        if (institutionalId.isEmpty()) missing.add("university ID");
        if (email.isEmpty()) missing.add("email");
        if (initialPassword.isEmpty()) missing.add("initial password");
        return missing;
    }

    public String getFullName() {
        return fullName;
    }

    public String getInstitutionalId() {
        return institutionalId;
    }

    public String getEmail() {
        return email;
    }

    public String getInitialPassword() {
        return initialPassword;
    }

    public double getDepositAmount() {
        return depositAmount;
    }
}
