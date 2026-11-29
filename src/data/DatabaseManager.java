package data;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {
    public static final String DEFAULT_FILE = "data/exchange.db";

    private static final int SCHEMA_VERSION = 3;

    private final Connection connection;

    public DatabaseManager() throws SQLException {
        this(DEFAULT_FILE);
    }

    public DatabaseManager(String filePath) throws SQLException {
        File folder = new File(filePath).getAbsoluteFile().getParentFile();
        if (folder != null) {
            folder.mkdirs();
        }
        connection = DriverManager.getConnection("jdbc:sqlite:" + filePath);
        resetIfOutOfDate();
        createTables();
    }

    private void resetIfOutOfDate() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            int storedVersion;
            try (ResultSet result = statement.executeQuery("PRAGMA user_version")) {
                result.next();
                storedVersion = result.getInt(1);
            }
            if (storedVersion != SCHEMA_VERSION) {
                statement.executeUpdate("DROP TABLE IF EXISTS users");
                statement.executeUpdate("DROP TABLE IF EXISTS holdings");
                statement.executeUpdate("DROP TABLE IF EXISTS stocks");
                statement.executeUpdate("DROP TABLE IF EXISTS trades");
                statement.executeUpdate("DROP TABLE IF EXISTS watchlist");
                statement.executeUpdate("DROP TABLE IF EXISTS alerts");
                statement.executeUpdate("PRAGMA user_version = " + SCHEMA_VERSION);
            }
        }
    }

    private void createTables() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS users ("
                    + " username TEXT PRIMARY KEY,"
                    + " name     TEXT NOT NULL,"
                    + " password TEXT NOT NULL,"
                    + " cash     REAL NOT NULL)");

            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS holdings ("
                    + " username TEXT NOT NULL,"
                    + " symbol   TEXT NOT NULL,"
                    + " shares   INTEGER NOT NULL,"
                    + " PRIMARY KEY (username, symbol))");

            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS stocks ("
                    + " symbol     TEXT PRIMARY KEY,"
                    + " name       TEXT NOT NULL,"
                    + " last_price REAL NOT NULL)");

            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS trades ("
                    + " id       INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + " time     TEXT NOT NULL,"
                    + " symbol   TEXT NOT NULL,"
                    + " buyer    TEXT NOT NULL,"
                    + " seller   TEXT NOT NULL,"
                    + " buyer_username  TEXT NOT NULL,"
                    + " seller_username TEXT NOT NULL,"
                    + " quantity INTEGER NOT NULL,"
                    + " price    REAL NOT NULL)");

            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS watchlist ("
                    + " username TEXT NOT NULL,"
                    + " symbol   TEXT NOT NULL,"
                    + " PRIMARY KEY (username, symbol))");

            statement.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS alerts ("
                    + " id        INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + " username  TEXT NOT NULL,"
                    + " symbol    TEXT NOT NULL,"
                    + " direction TEXT NOT NULL,"
                    + " target    REAL NOT NULL,"
                    + " created   TEXT NOT NULL,"
                    + " triggered_price REAL,"
                    + " triggered_time  TEXT)");
        }
    }

    public Connection getConnection() {
        return connection;
    }

    public void close() {
        try {
            connection.close();
        } catch (SQLException e) {
            System.err.println("Could not close the database: " + e.getMessage());
        }
    }
}
