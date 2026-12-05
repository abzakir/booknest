package booknest.db.dao;

import booknest.bl.domain.Payment;

import java.time.LocalDate;
import java.util.List;

/** Table PAYMENT. */
public interface PaymentDAO {

    void insert(Payment payment);

    List<Payment> findBetween(LocalDate from, LocalDate to);
}
