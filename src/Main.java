import java.sql.SQLException;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

import bot.BotTrader;
import data.AlertDAO;
import data.DatabaseAlertListener;
import data.DatabaseManager;
import data.DatabaseTradeListener;
import data.StockDAO;
import data.TradeDAO;
import data.UserDAO;
import data.WatchlistDAO;
import data.TradeRecord;
import engine.AlertMonitor;
import engine.CandleHistory;
import engine.MatchingEngine;
import model.PriceAlert;
import engine.PriceHistory;
import gui.ExchangeServices;
import gui.LoginFrame;
import model.Stock;

public class Main {
    private static final int BOT_DELAY_MILLIS = 250;
    private static final int NUMBER_OF_BOTS = 4;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                start();
            }
        });
    }

    private static void start() {
        useNimbusLookAndFeel();

        final DatabaseManager database;
        UserDAO userDAO;
        StockDAO stockDAO;
        TradeDAO tradeDAO;
        WatchlistDAO watchlistDAO;
        AlertDAO alertDAO;
        MatchingEngine engine = new MatchingEngine();
        PriceHistory priceHistory = new PriceHistory();
        AlertMonitor alertMonitor = new AlertMonitor();
        CandleHistory candleHistory = new CandleHistory();

        try {
            database = new DatabaseManager();
            userDAO = new UserDAO(database);
            stockDAO = new StockDAO(database);
            tradeDAO = new TradeDAO(database);
            watchlistDAO = new WatchlistDAO(database);
            alertDAO = new AlertDAO(database);

            Map<String, Stock> stocksBySymbol = new HashMap<>();
            for (Stock stock : stockDAO.loadAll()) {
                engine.addStock(stock);
                priceHistory.track(stock);
                stocksBySymbol.put(stock.getSymbol(), stock);
            }

            for (PriceAlert alert : alertDAO.loadAll(stocksBySymbol)) {
                alertMonitor.restore(alert);
            }

            DateTimeFormatter timeFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            for (TradeRecord record : tradeDAO.loadAll()) {
                candleHistory.addTrade(record.getSymbol(), LocalDateTime.parse(record.getTime(), timeFormat),
                        record.getPrice(), record.getQuantity());
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null,
                    "Could not open the database:\n" + e.getMessage(),
                    "Mini Stock Exchange", JOptionPane.ERROR_MESSAGE);
            return;
        }

        engine.addTradeListener(new DatabaseTradeListener(userDAO, stockDAO, tradeDAO));
        engine.addTradeListener(priceHistory);
        engine.addTradeListener(alertMonitor);
        engine.addTradeListener(candleHistory);
        alertMonitor.addAlertListener(new DatabaseAlertListener(alertDAO));

        final String[] botNames = {"Bot Alpha", "Bot Beta", "Bot Gamma", "Bot Delta"};
        final BotTrader[] bots = new BotTrader[NUMBER_OF_BOTS];
        for (int i = 0; i < NUMBER_OF_BOTS; i++) {
            bots[i] = new BotTrader(botNames[i], engine, BOT_DELAY_MILLIS);
            startOnNewThread(bots[i]);
        }

        Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
            @Override
            public void run() {
                for (BotTrader bot : bots) {
                    bot.stop();
                }
                database.close();
            }
        }));

        ExchangeServices services = new ExchangeServices(engine, priceHistory, userDAO, tradeDAO,
                watchlistDAO, alertDAO, alertMonitor, candleHistory);
        new LoginFrame(services).setVisible(true);
    }

    private static void startOnNewThread(BotTrader bot) {
        Thread thread = new Thread(bot, bot.getName());

        thread.setDaemon(true);
        thread.start();
    }

    private static void useNimbusLookAndFeel() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                }
            }
        } catch (Exception e) {
            System.err.println("Could not set the Nimbus theme: " + e.getMessage());
        }
    }
}
