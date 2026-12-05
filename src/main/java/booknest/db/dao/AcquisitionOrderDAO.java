package booknest.db.dao;

import booknest.bl.domain.AcquisitionOrder;

import java.util.List;

/** Tables ACQUISITION_ORDER and ORDER_LINE (the lines are part of the order: composition). */
public interface AcquisitionOrderDAO {

    /** INSERT the order and all of its lines. */
    void insert(AcquisitionOrder order);

    /** UPDATE status, supplier and the received / invoiced figures of each line. */
    void update(AcquisitionOrder order);

    /** DELETE a draft order; ORDER_LINE rows go with it (ON DELETE CASCADE). */
    void delete(int orderId);

    AcquisitionOrder findById(int orderId);

    List<AcquisitionOrder> findAll();
}
