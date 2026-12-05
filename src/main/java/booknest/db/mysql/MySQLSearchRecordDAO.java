package booknest.db.mysql;

import booknest.bl.domain.SearchRecord;
import booknest.db.dao.SearchRecordDAO;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/** JDBC implementation of SearchRecordDAO (table SEARCH_RECORD). */
public class MySQLSearchRecordDAO extends MySQLBaseDAO implements SearchRecordDAO {

    @Override
    public void insert(SearchRecord r) {
        String sql = "INSERT INTO SEARCH_RECORD (membership_no, search_terms, result_count, searched_on)"
                + " VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = prepareInsert(sql)) {
            setNullableString(ps, 1, r.getMember() == null ? null : r.getMember().getMembershipNo());
            ps.setString(2, r.getSearchTerms());
            ps.setInt(3, r.getResultCount());
            setTimestamp(ps, 4, r.getSearchedOn());
            ps.executeUpdate();
            r.assignId(generatedKey(ps));
        } catch (SQLException e) {
            throw fail("save the search in the demand log", e);
        }
    }

    @Override
    public Map<String, Integer> findUnmetSearches(int limit) {
        String sql = "SELECT search_terms, COUNT(*) AS times FROM SEARCH_RECORD WHERE result_count = 0"
                + " GROUP BY search_terms ORDER BY times DESC, search_terms LIMIT ?";
        Map<String, Integer> map = new LinkedHashMap<>();
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(rs.getString(1), rs.getInt(2));
                }
            }
            return map;
        } catch (SQLException e) {
            throw fail("load unmet searches", e);
        }
    }
}
