package data;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Saves and loads each user's watchlist: the stocks they have starred.
 * A Set is used because a stock is either on the list or not; it can
 * never be on it twice.
 */
public class WatchlistDAO {

    private final Connection connection;

    public WatchlistDAO(DatabaseManager database) {
        this.connection = database.getConnection();
    }

    /** The symbols this user is watching. */
    public Set<String> loadFor(String username) throws SQLException {
        Set<String> symbols = new LinkedHashSet<>();
        String sql = "SELECT symbol FROM watchlist WHERE username = ? ORDER BY rowid";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    symbols.add(result.getString("symbol"));
                }
            }
        }
        return symbols;
    }

    /** Star a stock. "OR IGNORE" means starring it twice does nothing. */
    public void add(String username, String symbol) throws SQLException {
        String sql = "INSERT OR IGNORE INTO watchlist (username, symbol) VALUES (?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            statement.setString(2, symbol);
            statement.executeUpdate();
        }
    }

    /** Un-star a stock. */
    public void remove(String username, String symbol) throws SQLException {
        String sql = "DELETE FROM watchlist WHERE username = ? AND symbol = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            statement.setString(2, symbol);
            statement.executeUpdate();
        }
    }
}
