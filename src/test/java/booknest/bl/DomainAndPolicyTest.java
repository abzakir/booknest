package booknest.bl;

import booknest.bl.domain.AcquisitionOrder;
import booknest.bl.domain.BookCopy;
import booknest.bl.domain.Charge;
import booknest.bl.domain.CopyStatus;
import booknest.bl.domain.Librarian;
import booknest.bl.domain.Loan;
import booknest.bl.domain.LossKind;
import booknest.bl.domain.Member;
import booknest.bl.domain.MemberStatus;
import booknest.bl.domain.MembershipCategory;
import booknest.bl.domain.OrderLine;
import booknest.bl.domain.OrderStatus;
import booknest.bl.domain.OverdueFine;
import booknest.bl.domain.ReplacementCharge;
import booknest.bl.domain.Title;
import booknest.bl.exception.ValidationException;
import booknest.bl.service.FinePolicy;
import booknest.bl.service.LoanPolicy;
import booknest.bl.service.PerDayFineStrategy;
import booknest.bl.service.Validator;
import booknest.bl.service.WorkingDayFineStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit tests of the Information Experts and the policies (no database needed). */
class DomainAndPolicyTest {

    private static final LocalDate TODAY = LocalDate.now();

    private MembershipCategory undergrad;
    private Member member;
    private Title title;

    @BeforeEach
    void setUp() {
        undergrad = new MembershipCategory(1, "Undergraduate", 3, 14, 2000, 2, 2);
        member = new Member("BN-10001", "Ali Raza", "23I-0101", "ali@booknest.edu.pk", MemberStatus.ACTIVE,
                TODAY.minusDays(100), TODAY.plusDays(265), true, undergrad, null);
        title = new Title(1, "9789300145178", "Applying UML and Patterns", "Craig Larman", "Software Engineering",
                "CS-3004", 2004, 6500, false);
    }

    private BookCopy copy(String acc) {
        BookCopy c = new BookCopy(acc, title, "SE-A1", CopyStatus.ON_LOAN, "GOOD", TODAY.minusYears(1));
        title.attachCopy(c);
        return c;
    }

    private Loan loan(String acc, int issuedDaysAgo, int dueInDays) {
        Loan l = new Loan(0, member, copy(acc), TODAY.minusDays(issuedDaysAgo), TODAY.plusDays(dueInDays), null, 0, null);
        member.addLoan(l);
        return l;
    }

    // ------------------------------------------------------------------ Loan (Information Expert)

    @Test
    void loanDaysLateAndOverdue() {
        Loan late = loan("ACC-00001", 24, -10);
        assertTrue(late.isOverdue(TODAY));
        assertEquals(10, late.daysLate(TODAY));
        Loan fine = loan("ACC-00002", 2, 12);
        assertFalse(fine.isOverdue(TODAY));
        assertEquals(0, fine.daysLate(TODAY));
    }

    @Test
    void loanRenewAndClose() {
        Loan l = loan("ACC-00001", 2, 12);
        l.renew(TODAY.plusDays(26));
        assertEquals(1, l.getRenewalCount());
        assertEquals(TODAY.plusDays(26), l.getDueDate());
        assertThrows(IllegalArgumentException.class, () -> l.renew(TODAY));
        l.close(TODAY);
        assertFalse(l.isActive());
        assertThrows(IllegalStateException.class, () -> l.close(TODAY));
    }

    // ------------------------------------------------------------------ Member (Information Expert)

    @Test
    void memberRemainingLimitAndOverdue() {
        assertEquals(3, member.remainingLimit());
        loan("ACC-00001", 2, 12);
        loan("ACC-00002", 2, 12);
        assertEquals(1, member.remainingLimit());
        assertFalse(member.hasOverdue());
        loan("ACC-00003", 30, -3);
        assertEquals(0, member.remainingLimit());
        assertTrue(member.hasOverdue());
    }

    @Test
    void memberActiveAndOutstanding() {
        assertTrue(member.isActive());
        Loan l = loan("ACC-00001", 30, -5);
        member.addCharge(new OverdueFine(member, l, 100, 5, 20, TODAY));
        member.addCharge(new ReplacementCharge(member, l, 6650, "LOST", "LIB-01", TODAY));
        assertEquals(6750, member.outstandingTotal(), 0.001);
        member.setStatus(MemberStatus.SUSPENDED, "Unpaid fines");
        assertFalse(member.isActive());
        assertNotNull(member.inactiveReason());
        assertThrows(IllegalArgumentException.class, () -> member.setStatus(MemberStatus.ACTIVE, " "));
    }

    @Test
    void chargeHierarchyIsPolymorphic() {
        Loan l = loan("ACC-00001", 30, -5);
        List<Charge> charges = List.of(new OverdueFine(member, l, 100, 5, 20, TODAY),
                new ReplacementCharge(member, l, 6650, "LOST", "LIB-01", TODAY));
        assertTrue(charges.get(0).getReason().startsWith("Overdue fine"));
        assertTrue(charges.get(1).getReason().startsWith("Replacement charge"));
        assertTrue(charges.get(0).isOutstanding());
        charges.get(0).waive();
        assertFalse(charges.get(0).isOutstanding());
        assertTrue(charges.get(0).isWaived());
    }

    // ------------------------------------------------------------------ FinePolicy (GoF Strategy)

    @Test
    void perDayFine() {
        FinePolicy policy = new FinePolicy(new PerDayFineStrategy(), 20, 150);
        Loan l = loan("ACC-00001", 24, -10);
        assertEquals(200.0, policy.overdueFineFor(l, TODAY), 0.001);
        assertEquals(0.0, policy.overdueFineFor(loan("ACC-00002", 1, 13), TODAY), 0.001);
    }

    @Test
    void workingDayFineSkipsWeekends() {
        WorkingDayFineStrategy s = new WorkingDayFineStrategy();
        LocalDate friday = LocalDate.of(2026, 11, 20);          // a Friday
        LocalDate nextFriday = LocalDate.of(2026, 11, 27);
        assertEquals(5, s.chargeableDays(friday, nextFriday));  // Mon..Fri
        assertEquals(7, new PerDayFineStrategy().chargeableDays(friday, nextFriday));
        FinePolicy policy = new FinePolicy(s, 20, 150);
        assertEquals(s.getName(), policy.getStrategy().getName());
    }

    @Test
    void replacementChargeIsPricePlusProcessing() {
        FinePolicy policy = new FinePolicy(new PerDayFineStrategy(), 20, 150);
        assertEquals(6650.0, policy.replacementChargeFor(copy("ACC-00009"), LossKind.LOST), 0.001);
    }

    // ------------------------------------------------------------------ LoanPolicy

    @Test
    void dueDateUsesCategoryPeriod() {
        LoanPolicy policy = new LoanPolicy(500);
        assertEquals(TODAY.plusDays(14), policy.dueDateFor(undergrad, TODAY));
    }

    @Test
    void canBorrowRules() {
        LoanPolicy policy = new LoanPolicy(500);
        assertTrue(policy.canBorrow(member, 0));
        loan("ACC-00001", 2, 12);
        loan("ACC-00002", 2, 12);
        loan("ACC-00003", 2, 12);
        assertFalse(policy.canBorrow(member, 3));
        assertTrue(policy.borrowRefusal(member, 3).contains("limit is full"));
    }

    @Test
    void unpaidFinesAboveLimitBlockBorrowing() {
        LoanPolicy policy = new LoanPolicy(500);
        Loan l = loan("ACC-00001", 20, 1);
        member.addCharge(new OverdueFine(member, l, 600, 30, 20, TODAY));
        assertFalse(policy.canBorrow(member, 0));
        assertTrue(policy.borrowRefusal(member, 0).contains("above the limit"));
    }

    @Test
    void renewRules() {
        LoanPolicy policy = new LoanPolicy(500);
        Loan ok = loan("ACC-00001", 2, 12);
        assertTrue(policy.canRenew(ok));
        Loan used = new Loan(0, member, copy("ACC-00004"), TODAY.minusDays(30), TODAY.plusDays(2), null, 2, null);
        assertFalse(policy.canRenew(used));
        assertTrue(policy.renewRefusal(used, TODAY).contains("renewals"));
        Loan late = loan("ACC-00005", 30, -1);
        assertTrue(policy.renewRefusal(late, TODAY).contains("late"));
        assertNull(policy.renewRefusal(ok, TODAY));
    }

    // ------------------------------------------------------------------ AcquisitionOrder (composition)

    @Test
    void orderCreatesLinesAndReceivesPartially() {
        AcquisitionOrder order = new AcquisitionOrder(new Librarian("LIB-01", "Ayesha Khan", null, "A"), TODAY);
        OrderLine line = order.addLine(title, 3, 6500);
        assertEquals(19500, order.totalCommitted(), 0.001);
        order.place(new booknest.bl.domain.BookSupplier(1, "Liberty", "x"));
        order.receive(line, 1);
        assertEquals(OrderStatus.PARTIAL, order.getStatus());
        assertEquals(2, line.outstandingCopies());
        assertFalse(order.isComplete());
        order.receive(line, 2);
        assertTrue(order.isComplete());
        assertEquals(OrderStatus.COMPLETE, order.getStatus());
        assertThrows(IllegalStateException.class, () -> order.receive(line, 1));
    }

    // ------------------------------------------------------------------ Validator

    @Test
    void isbnCheckDigits() throws ValidationException {
        assertEquals("9780132350884", Validator.isbn("978-0-13-235088-4"));
        assertEquals("0306406152", Validator.isbn("0-306-40615-2"));
        assertThrows(ValidationException.class, () -> Validator.isbn("9780132350885"));
        assertThrows(ValidationException.class, () -> Validator.isbn("12345"));
    }

    @Test
    void identifiersAndAmounts() throws ValidationException {
        assertEquals("BN-10001", Validator.membershipNo("bn-10001"));
        assertThrows(ValidationException.class, () -> Validator.membershipNo("10001"));
        assertEquals("ACC-00001", Validator.accessionNo("acc-00001"));
        assertThrows(ValidationException.class, () -> Validator.amount("Amount", 10.555));
        assertThrows(ValidationException.class, () -> Validator.amount("Amount", -1));
        assertEquals(10.55, Validator.amount("Amount", 10.55), 0.0001);
        assertTrue(Validator.luhn("4111111111111111"));
        assertFalse(Validator.luhn("4111111111111112"));
    }
}
