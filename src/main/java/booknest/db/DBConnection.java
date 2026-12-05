package booknest.db;

import booknest.bl.exception.DataAccessException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * GoF: Singleton - one connection manager for the whole application.
 * Reads db.url, db.user and db.password from db.properties (working folder first,
 * then the classpath), so each team member can point it at their own MySQL database.
 *
 * Every DAO borrows the same Connection, which lets a use case run several DAO calls
 * inside one transaction (Issue Book, Return Book, Pay Fine).
 *
 * If nothing answers on the database port and db.properties names a local server folder
 * (db.server.home / db.server.config), the server is started first (LocalDatabaseServer),
 * so the app connects by itself on every run.
 */
public final class DBConnection {

    public static final String DRIVER = "com.mysql.cj.jdbc.Driver";
    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/booknest";

    private static DBConnection instance;

    private final Properties props;
    private final String url;
    private final String user;
    private final String password;
    private Connection connection;

    private DBConnection() {
        props = loadProperties();
        this.url = props.getProperty("db.url", DEFAULT_URL).trim();
        this.user = props.getProperty("db.user", "booknest").trim();
        this.password = props.getProperty("db.password", "booknest123");
        Runtime.getRuntime().addShutdownHook(new Thread(this::close));
    }

    /** GoF: Singleton - synchronized lazy creation. */
    public static synchronized DBConnection getInstance() {
        if (instance == null) {
            instance = new DBConnection();
        }
        return instance;
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        Path local = Path.of("db.properties");
        try {
            if (Files.exists(local)) {
                try (InputStream in = Files.newInputStream(local)) {
                    props.load(in);
                }
            } else {
                try (InputStream in = DBConnection.class.getResourceAsStream("/db.properties")) {
                    if (in != null) {
                        props.load(in);
                    }
                }
            }
        } catch (IOException e) {
            // fall back to the defaults; the connection attempt will report any problem
        }
        return props;
    }

    /**
     * Returns the shared connection, opening (or re-opening) it when needed.
     * @throws DataAccessException "Cannot connect to database" when MySQL is not reachable
     */
    public synchronized Connection getConnection() {
        try {
            if (connection == null || connection.isClosed() || !connection.isValid(2)) {
                connection = open();
            }
            return connection;
        } catch (SQLException first) {
            connection = null;
            String state = first.getSQLState() == null ? "" : first.getSQLState();
            if (state.startsWith("28")) {
                throw new DataAccessException("MySQL is running but refused the login of user '" + user
                        + "'. Check db.user and db.password in db.properties.", first);
            }
            if (first.getErrorCode() == 1049) {
                throw new DataAccessException("MySQL is running but the database in db.url does not exist. "
                        + "Run database/01_create_tables.sql and 02_seed_data.sql.", first);
            }
            // Nothing answered: start the project's own MySQL server (if db.properties names one) and retry.
            if (LocalDatabaseServer.ensureRunning(props, url)) {
                for (int attempt = 0; attempt < 20; attempt++) {
                    try {
                        connection = open();
                        return connection;
                    } catch (SQLException stillStarting) {
                        LocalDatabaseServer.pause(500);
                    }
                }
            }
            throw new DataAccessException(DataAccessException.CANNOT_CONNECT, first);
        }
    }

    private Connection open() throws SQLException {
        try {
            Class.forName(DRIVER);
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL Connector/J is missing", e);
        }
        DriverManager.setLoginTimeout(5);
        Connection c = DriverManager.getConnection(withTimeouts(url), user, password);
        c.setAutoCommit(true);
        return c;
    }

    private static String withTimeouts(String url) {
        if (!url.startsWith("jdbc:mysql")) {
            return url;
        }
        String sep = url.contains("?") ? "&" : "?";
        return url + sep + "connectTimeout=5000&socketTimeout=30000&serverTimezone=UTC";
    }

    public synchronized void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException ignored) {
            // closing at shutdown; nothing useful to report
        } finally {
            connection = null;
        }
    }

    public String getUrl() {
        return url;
    }

    public String getUser() {
        return user;
    }
}
