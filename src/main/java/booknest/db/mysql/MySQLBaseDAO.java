package booknest.db.mysql;

import booknest.bl.exception.DataAccessException;
import booknest.db.DBConnection;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Shared JDBC plumbing for the MySQL DAOs: the connection, PreparedStatement helpers
 * and the translation of SQLException into DataAccessException (never a stack trace in the UI).
 */
abstract class MySQLBaseDAO {

    protected Connection conn() {
        return DBConnection.getInstance().getConnection();
    }

    /** Wraps a SQLException in a DataAccessException with a message a user can read. */
    protected DataAccessException fail(String action, SQLException e) {
        String state = e.getSQLState() == null ? "" : e.getSQLState();
        if (state.startsWith("08")) {
            return new DataAccessException(DataAccessException.CANNOT_CONNECT, e);
        }
        switch (e.getErrorCode()) {
            case 1062:
                return new DataAccessException("Could not " + action + ": that record already exists.", e);
            case 1451:
                return new DataAccessException("Could not " + action + ": other records still refer to it.", e);
            case 1452:
                return new DataAccessException("Could not " + action + ": a referenced record does not exist.", e);
            case 3819:
                return new DataAccessException("Could not " + action + ": a value breaks a database rule.", e);
            case 1146:
                return new DataAccessException("Could not " + action
                        + ": a table is missing. Run database/01_create_tables.sql first.", e);
            default:
                return new DataAccessException("Database error while trying to " + action + " (" + e.getMessage() + ")", e);
        }
    }

    /** Reads the generated AUTO_INCREMENT key of the last INSERT. */
    protected int generatedKey(PreparedStatement ps) throws SQLException {
        try (ResultSet keys = ps.getGeneratedKeys()) {
            if (keys.next()) {
                return keys.getInt(1);
            }
        }
        throw new SQLException("No generated key was returned");
    }

    protected PreparedStatement prepareInsert(String sql) throws SQLException {
        return conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
    }

    protected static void setDate(PreparedStatement ps, int index, LocalDate date) throws SQLException {
        if (date == null) {
            ps.setNull(index, Types.DATE);
        } else {
            ps.setDate(index, Date.valueOf(date));
        }
    }

    protected static void setTimestamp(PreparedStatement ps, int index, LocalDateTime time) throws SQLException {
        if (time == null) {
            ps.setNull(index, Types.TIMESTAMP);
        } else {
            ps.setTimestamp(index, Timestamp.valueOf(time));
        }
    }

    protected static void setNullableString(PreparedStatement ps, int index, String value) throws SQLException {
        if (value == null || value.isBlank()) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, value);
        }
    }

    protected static void setNullableInt(PreparedStatement ps, int index, int value) throws SQLException {
        if (value == 0) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, value);
        }
    }

    protected static LocalDate date(ResultSet rs, String column) throws SQLException {
        Date d = rs.getDate(column);
        return d == null ? null : d.toLocalDate();
    }

    protected static LocalDateTime timestamp(ResultSet rs, String column) throws SQLException {
        Timestamp t = rs.getTimestamp(column);
        return t == null ? null : t.toLocalDateTime();
    }

    /** Count queries: SELECT COUNT(*) ... with optional parameters. */
    protected int count(String action, String sql, Object... params) {
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw fail(action, e);
        }
    }
}
