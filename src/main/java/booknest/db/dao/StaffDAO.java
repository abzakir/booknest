package booknest.db.dao;

import booknest.bl.domain.Staff;

import java.util.List;

/** Table STAFF (stores the whole Staff hierarchy; role decides the subclass). */
public interface StaffDAO {

    /** @return a Librarian or a LibraryAdministrator, or null */
    Staff findById(String staffId);

    /** @return the BCrypt hash of an active staff account, or null */
    String findPasswordHash(String staffId);

    List<Staff> findAll();
}
