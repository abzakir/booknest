package booknest.db.dao;

import java.util.Map;

/** Table APP_SETTING (e.g. FINE_STRATEGY = PER_DAY, DAILY_FINE = 20, FINE_LIMIT = 500). */
public interface SettingDAO {

    /** @return the stored value, or null when the key is not set */
    String get(String key);

    Map<String, String> findAll();

    /** INSERT or UPDATE the value. */
    void set(String key, String value);
}
