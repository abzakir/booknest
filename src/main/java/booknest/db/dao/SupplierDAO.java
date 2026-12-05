package booknest.db.dao;

import booknest.bl.domain.BookSupplier;

import java.util.List;

/** Table BOOK_SUPPLIER. */
public interface SupplierDAO {

    List<BookSupplier> findAll();

    BookSupplier findById(int supplierId);
}
