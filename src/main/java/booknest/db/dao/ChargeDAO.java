package booknest.db.dao;

import booknest.bl.domain.Charge;
import booknest.bl.domain.Member;

import java.time.LocalDate;
import java.util.List;

/**
 * Table CHARGE. One table stores the whole Charge hierarchy; charge_type decides
 * whether a row becomes an OverdueFine or a ReplacementCharge.
 */
public interface ChargeDAO {

    void insert(Charge charge);

    /** UPDATE settled and payment_id. */
    void update(Charge charge);

    List<Charge> findOutstandingByMember(Member member);

    List<Charge> findByMember(Member member);

    List<Charge> findRaisedBetween(LocalDate from, LocalDate to);

    double sumOutstanding();
}
