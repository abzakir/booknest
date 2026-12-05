package booknest.db.dao;

import booknest.bl.domain.MembershipCategory;

import java.util.List;

/** Table MEMBERSHIP_CATEGORY. */
public interface CategoryDAO {

    List<MembershipCategory> findAll();

    MembershipCategory findById(int categoryId);
}
