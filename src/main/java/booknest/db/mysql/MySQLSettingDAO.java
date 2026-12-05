package booknest.db.mysql;

import booknest.db.dao.SettingDAO;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/** JDBC implementation of SettingDAO (table APP_SETTING). */
public class MySQLSettingDAO extends MySQLBaseDAO implements SettingDAO {

    @Override
    public String get(String key) {
        try (PreparedStatement ps = conn().prepareStatement(
                "SELECT setting_value FROM APP_SETTING WHERE setting_key = ?")) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        } catch (SQLException e) {
            throw fail("read setting " + key, e);
        }
    }

    @Override
    public Map<String, String> findAll() {
        Map<String, String> map = new LinkedHashMap<>();
        try (PreparedStatement ps = conn().prepareStatement(
                "SELECT setting_key, setting_value FROM APP_SETTING ORDER BY setting_key");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString(1), rs.getString(2));
            }
            return map;
        } catch (SQLException e) {
            throw fail("read settings", e);
        }
    }

    @Override
    public void set(String key, String value) {
        String sql = "INSERT INTO APP_SETTING (setting_key, setting_value) VALUES (?, ?)"
                + " ON DUPLICATE KEY UPDATE setting_value = VALUES(setting_value)";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, key);
            ps.setString(2, value);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw fail("save setting " + key, e);
        }
    }
}
