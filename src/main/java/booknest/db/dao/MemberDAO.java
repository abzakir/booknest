package booknest.db.dao;

import booknest.bl.domain.Member;

import java.util.List;
import java.util.Map;

/** Table MEMBER. GRASP: Pure Fabrication, Protected Variations (interface hides JDBC). */
public interface MemberDAO {

    /** @return the member with its category, or null when there is none */
    Member findByMembershipNo(String membershipNo);

    Member findByInstitutionalId(String institutionalId);

    /** Members whose number, university ID or name contains the text. */
    List<Member> search(String text);

    void insert(Member member, String passwordHash);

    void update(Member member);

    /** Next free number in the BN-nnnnn series. */
    String nextMembershipNo();

    String findPasswordHash(String membershipNo);

    int countAll();

    /** Category name -> number of members (UC-12 "Category distribution" report). */
    Map<String, Integer> countByCategory();
}
