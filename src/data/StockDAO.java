package data;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import model.Stock;

public class StockDAO {
    private final Connection connection;

    public StockDAO(DatabaseManager database) {
        this.connection = database.getConnection();
    }

    private static final String[][] DEFAULT_STOCKS = {
            {"AAPL", "Apple", "340.00"},
            {"MSFT", "Microsoft", "530.00"},
            {"GOOGL", "Alphabet (Google)", "320.00"},
            {"AMZN", "Amazon", "225.00"},
            {"TSLA", "Tesla", "400.00"},
            {"NVDA", "Nvidia", "215.00"},
            {"META", "Meta", "650.00"},
            {"NFLX", "Netflix", "100.00"},
            {"JPM", "JPMorgan Chase", "335.00"},
            {"DIS", "Disney", "110.00"},
            {"AVGO", "Broadcom", "350.00"},
            {"TSM", "TSMC", "290.00"},
            {"BRK.B", "Berkshire Hathaway", "490.00"},
            {"ARAMCO", "Saudi Aramco", "25.00"},
            {"LLY", "Eli Lilly", "900.00"},
            {"WMT", "Walmart", "100.00"},
            {"V", "Visa", "340.00"},
            {"ORCL", "Oracle", "250.00"},
            {"MA", "Mastercard", "560.00"},
            {"XOM", "Exxon Mobil", "115.00"},
            {"COST", "Costco", "920.00"},
            {"JNJ", "Johnson & Johnson", "190.00"},
            {"HD", "Home Depot", "370.00"},
            {"PG", "Procter & Gamble", "150.00"},
            {"ABBV", "AbbVie", "220.00"},
            {"BAC", "Bank of America", "52.00"},
            {"KO", "Coca-Cola", "70.00"},
            {"PLTR", "Palantir", "180.00"},
            {"AMD", "AMD", "230.00"},
            {"ASML", "ASML", "1000.00"},
            {"SAP", "SAP", "250.00"},
            {"BABA", "Alibaba", "160.00"},
            {"TCEHY", "Tencent", "80.00"},
            {"SSNLF", "Samsung Electronics", "70.00"},
            {"NVO", "Novo Nordisk", "50.00"},
            {"NSRGY", "Nestle", "100.00"},
            {"LVMUY", "LVMH", "140.00"},
            {"RHHBY", "Roche", "40.00"},
            {"TM", "Toyota", "200.00"},
            {"CSCO", "Cisco", "75.00"},
            {"CRM", "Salesforce", "250.00"},
            {"CVX", "Chevron", "155.00"},
            {"IBM", "IBM", "290.00"},
            {"MCD", "McDonald's", "300.00"},
            {"PEP", "PepsiCo", "150.00"},
            {"AZN", "AstraZeneca", "85.00"},
            {"SHEL", "Shell", "75.00"},
            {"HSBC", "HSBC", "70.00"},
            {"RELIANCE", "Reliance Industries", "17.00"},
            {"UNH", "UnitedHealth", "330.00"},
    };

    public List<Stock> loadAll() throws SQLException {
        if (isEmpty()) {
            for (String[] row : DEFAULT_STOCKS) {
                insert(new Stock(row[0], row[1], Double.parseDouble(row[2])));
            }
        }

        List<Stock> stocks = new ArrayList<>();
        String sql = "SELECT symbol, name, last_price FROM stocks ORDER BY rowid";
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                stocks.add(new Stock(result.getString("symbol"), result.getString("name"),
                        result.getDouble("last_price")));
            }
        }
        return stocks;
    }

    private boolean isEmpty() throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM stocks")) {
            result.next();
            return result.getInt(1) == 0;
        }
    }

    private void insert(Stock stock) throws SQLException {
        String sql = "INSERT INTO stocks (symbol, name, last_price) VALUES (?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, stock.getSymbol());
            statement.setString(2, stock.getName());
            statement.setDouble(3, stock.getLastPrice());
            statement.executeUpdate();
        }
    }

    public void updatePrice(Stock stock) throws SQLException {
        String sql = "UPDATE stocks SET last_price = ? WHERE symbol = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDouble(1, stock.getLastPrice());
            statement.setString(2, stock.getSymbol());
            statement.executeUpdate();
        }
    }
}
