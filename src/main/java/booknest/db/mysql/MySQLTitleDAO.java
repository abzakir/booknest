package booknest.db.mysql;

import booknest.bl.domain.SearchCriteria;
import booknest.bl.domain.Title;
import booknest.db.dao.TitleDAO;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** JDBC implementation of TitleDAO (table TITLE). */
public class MySQLTitleDAO extends MySQLBaseDAO implements TitleDAO {

    private static final String SELECT = "SELECT " + Rows.TITLE_COLS + " FROM TITLE t";

    @Override
    public Title findById(int titleId) {
        return findOne("find title " + titleId, SELECT + " WHERE t.title_id = ?", titleId);
    }

    @Override
    public Title findByIsbn(String isbn) {
        return findOne("check the ISBN", SELECT + " WHERE t.isbn = ?", isbn);
    }

    private Title findOne(String action, String sql, Object param) {
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setObject(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Rows.title(rs) : null;
            }
        } catch (SQLException e) {
            throw fail(action, e);
        }
    }

    /**
     * The WHERE clause is built from fixed fragments only; every user value is a
     * PreparedStatement parameter, so the search cannot be used for SQL injection.
     */
    @Override
    public List<Title> search(SearchCriteria c) {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE 1 = 1");
        List<Object> params = new ArrayList<>();
        String kw = c.getKeyword();
        if (!kw.isEmpty()) {
            String like = "%" + kw + "%";
            switch (c.getField()) {
                case TITLE -> { sql.append(" AND t.name LIKE ?"); params.add(like); }
                case AUTHOR -> { sql.append(" AND t.author LIKE ?"); params.add(like); }
                case SUBJECT -> { sql.append(" AND t.subject LIKE ?"); params.add(like); }
                case ISBN -> { sql.append(" AND t.isbn LIKE ?"); params.add("%" + kw.replace("-", "") + "%"); }
                case COURSE_CODE -> { sql.append(" AND t.course_code LIKE ?"); params.add(like); }
                default -> {
                    sql.append(" AND (t.name LIKE ? OR t.author LIKE ? OR t.subject LIKE ? OR t.isbn LIKE ?"
                            + " OR t.course_code LIKE ?)");
                    for (int i = 0; i < 5; i++) {
                        params.add(like);
                    }
                }
            }
        }
        if (c.getSubject() != null) {
            sql.append(" AND t.subject = ?");
            params.add(c.getSubject());
        }
        sql.append(c.getSort() == SearchCriteria.Sort.AUTHOR ? " ORDER BY t.author, t.name"
                : c.getSort() == SearchCriteria.Sort.NEWEST ? " ORDER BY t.publication_year DESC, t.name"
                : " ORDER BY t.name");
        return list("search the catalogue", sql.toString(), params);
    }

    @Override
    public List<Title> findSimilar(String keyword) {
        // Sounds-like match on the author and partial match on any single word of the keyword.
        StringBuilder sql = new StringBuilder(SELECT)
                .append(" WHERE SOUNDEX(t.author) = SOUNDEX(?) OR SOUNDEX(t.name) = SOUNDEX(?)");
        List<Object> params = new ArrayList<>();
        params.add(keyword);
        params.add(keyword);
        for (String word : keyword.split("\\s+")) {
            if (word.length() >= 3) {
                String stem = word.length() > 4 ? word.substring(0, 4) : word;
                sql.append(" OR t.name LIKE ? OR t.author LIKE ? OR t.subject LIKE ?");
                params.add("%" + stem + "%");
                params.add("%" + stem + "%");
                params.add("%" + stem + "%");
            }
        }
        sql.append(" ORDER BY t.name LIMIT 8");
        return list("find similar titles", sql.toString(), params);
    }

    @Override
    public List<Title> findAll() {
        return list("load the catalogue", SELECT + " ORDER BY t.name", List.of());
    }

    private List<Title> list(String action, String sql, List<Object> params) {
        Map<Integer, Title> titles = new LinkedHashMap<>();
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Title t = Rows.title(rs);
                    titles.putIfAbsent(t.getTitleId(), t);
                }
            }
            return new ArrayList<>(titles.values());
        } catch (SQLException e) {
            throw fail(action, e);
        }
    }

    @Override
    public void insert(Title t) {
        String sql = "INSERT INTO TITLE (isbn, name, author, subject, course_code, publication_year,"
                + " replacement_cost, reference_only) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = prepareInsert(sql)) {
            bind(ps, t);
            ps.executeUpdate();
            t.assignId(generatedKey(ps));
        } catch (SQLException e) {
            throw fail("add the title", e);
        }
    }

    @Override
    public void update(Title t) {
        String sql = "UPDATE TITLE SET isbn = ?, name = ?, author = ?, subject = ?, course_code = ?,"
                + " publication_year = ?, replacement_cost = ?, reference_only = ? WHERE title_id = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            bind(ps, t);
            ps.setInt(9, t.getTitleId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw fail("update the title", e);
        }
    }

    private void bind(PreparedStatement ps, Title t) throws SQLException {
        ps.setString(1, t.getIsbn());
        ps.setString(2, t.getName());
        ps.setString(3, t.getAuthor());
        ps.setString(4, t.getSubject());
        setNullableString(ps, 5, t.getCourseCode());
        if (t.getPublicationYear() == 0) {
            ps.setNull(6, Types.INTEGER);
        } else {
            ps.setInt(6, t.getPublicationYear());
        }
        ps.setDouble(7, t.getReplacementCost());
        ps.setBoolean(8, t.isReferenceOnly());
    }

    @Override
    public List<String> findSubjects() {
        List<String> list = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement("SELECT DISTINCT subject FROM TITLE ORDER BY subject");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(rs.getString(1));
            }
            return list;
        } catch (SQLException e) {
            throw fail("load subjects", e);
        }
    }

    @Override
    public int countAll() {
        return count("count titles", "SELECT COUNT(*) FROM TITLE");
    }
}
