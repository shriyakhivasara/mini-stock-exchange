package data;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import model.PriceAlert;
import model.Stock;

/**
 * Saves and loads price alerts, so they survive logging out and
 * restarting the program.
 */
public class AlertDAO {

    private final Connection connection;

    public AlertDAO(DatabaseManager database) {
        this.connection = database.getConnection();
    }

    /** Save a new alert and give it the id the database chose. */
    public synchronized void insert(PriceAlert alert) throws SQLException {
        String sql = "INSERT INTO alerts (username, symbol, direction, target, created) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, alert.getUsername());
            statement.setString(2, alert.getStock().getSymbol());
            statement.setString(3, alert.getDirection());
            statement.setDouble(4, alert.getTargetPrice());
            statement.setString(5, alert.getCreated().toString());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    alert.setId(keys.getInt(1));
                }
            }
        }
    }

    /** Record that an alert has gone off. */
    public synchronized void markTriggered(PriceAlert alert) throws SQLException {
        String sql = "UPDATE alerts SET triggered_price = ?, triggered_time = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDouble(1, alert.getTriggeredPrice());
            statement.setString(2, alert.getTriggeredTime().toString());
            statement.setInt(3, alert.getId());
            statement.executeUpdate();
        }
    }

    public synchronized void delete(PriceAlert alert) throws SQLException {
        String sql = "DELETE FROM alerts WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, alert.getId());
            statement.executeUpdate();
        }
    }

    /**
     * Load every user's alerts.
     *
     * @param stocksBySymbol the listed stocks, so each alert can point to the
     *                       real Stock object whose price the engine changes
     */
    public synchronized List<PriceAlert> loadAll(Map<String, Stock> stocksBySymbol) throws SQLException {
        List<PriceAlert> alerts = new ArrayList<>();
        String sql = "SELECT * FROM alerts ORDER BY id";
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                Stock stock = stocksBySymbol.get(result.getString("symbol"));
                if (stock == null) {
                    continue;                // the stock is no longer listed
                }
                PriceAlert alert = PriceAlert.create(result.getString("direction"), result.getString("username"),
                        stock, result.getDouble("target"), LocalDateTime.parse(result.getString("created")));
                alert.setId(result.getInt("id"));
                String triggeredTime = result.getString("triggered_time");
                if (triggeredTime != null) {
                    alert.markTriggered(result.getDouble("triggered_price"), LocalDateTime.parse(triggeredTime));
                }
                alerts.add(alert);
            }
        }
        return alerts;
    }
}
