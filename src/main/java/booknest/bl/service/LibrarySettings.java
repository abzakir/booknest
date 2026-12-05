package booknest.bl.service;

import booknest.db.dao.SettingDAO;

import java.util.Map;

/**
 * Typed access to the APP_SETTING table (the values the Administrator can change).
 * GRASP: Pure Fabrication / High Cohesion - only reads and writes settings.
 */
public class LibrarySettings {

    public static final String FINE_STRATEGY = "FINE_STRATEGY";
    public static final String DAILY_FINE = "DAILY_FINE";
    public static final String FINE_LIMIT = "FINE_LIMIT";
    public static final String PROCESSING_FEE = "PROCESSING_FEE";
    public static final String NOTIFY_CHANNEL = "NOTIFY_CHANNEL";
    public static final String ACQUISITION_BUDGET = "ACQUISITION_BUDGET";

    public static final double DEFAULT_DAILY_FINE = 20.0;
    public static final double DEFAULT_FINE_LIMIT = 500.0;
    public static final double DEFAULT_PROCESSING_FEE = 150.0;
    public static final double DEFAULT_BUDGET = 250000.0;

    private final SettingDAO settingDAO;

    public LibrarySettings(SettingDAO settingDAO) {
        this.settingDAO = settingDAO;
    }

    public String getText(String key, String fallback) {
        String value = settingDAO.get(key);
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    public double getNumber(String key, double fallback) {
        try {
            return Double.parseDouble(getText(key, String.valueOf(fallback)));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public double dailyFine() {
        return getNumber(DAILY_FINE, DEFAULT_DAILY_FINE);
    }

    public double fineLimit() {
        return getNumber(FINE_LIMIT, DEFAULT_FINE_LIMIT);
    }

    public double processingFee() {
        return getNumber(PROCESSING_FEE, DEFAULT_PROCESSING_FEE);
    }

    public double acquisitionBudget() {
        return getNumber(ACQUISITION_BUDGET, DEFAULT_BUDGET);
    }

    public String fineStrategy() {
        return getText(FINE_STRATEGY, "PER_DAY");
    }

    public String notifyChannel() {
        return getText(NOTIFY_CHANNEL, "EMAIL");
    }

    public Map<String, String> all() {
        return settingDAO.findAll();
    }

    public void set(String key, String value) {
        settingDAO.set(key, value);
    }
}
