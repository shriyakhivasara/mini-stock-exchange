package gui;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import data.AlertDAO;
import data.TradeDAO;
import data.UserDAO;
import data.WatchlistDAO;
import engine.AlertMonitor;
import engine.CandleHistory;
import engine.MatchingEngine;
import engine.PriceHistory;
import exceptions.InvalidAlertException;
import model.HumanTrader;
import model.PriceAlert;
import model.Stock;

public class ExchangeServices {
    public static final double STARTING_CASH = 100000.00;

    private final MatchingEngine engine;
    private final PriceHistory priceHistory;
    private final UserDAO userDAO;
    private final TradeDAO tradeDAO;
    private final WatchlistDAO watchlistDAO;
    private final AlertDAO alertDAO;
    private final AlertMonitor alertMonitor;
    private final CandleHistory candleHistory;

    private final Map<String, HumanTrader> activeTraders = new HashMap<>();

    public ExchangeServices(MatchingEngine engine, PriceHistory priceHistory, UserDAO userDAO,
                            TradeDAO tradeDAO, WatchlistDAO watchlistDAO, AlertDAO alertDAO,
                            AlertMonitor alertMonitor, CandleHistory candleHistory) {
        this.engine = engine;
        this.priceHistory = priceHistory;
        this.userDAO = userDAO;
        this.tradeDAO = tradeDAO;
        this.watchlistDAO = watchlistDAO;
        this.alertDAO = alertDAO;
        this.alertMonitor = alertMonitor;
        this.candleHistory = candleHistory;
    }

    public Set<String> loadWatchlist(String username) throws SQLException {
        return watchlistDAO.loadFor(username);
    }

    public void setWatched(String username, String symbol, boolean watched) throws SQLException {
        if (watched) {
            watchlistDAO.add(username, symbol);
        } else {
            watchlistDAO.remove(username, symbol);
        }
    }

    public PriceAlert createAlert(String username, Stock stock, boolean above, double target)
            throws InvalidAlertException, SQLException {
        String direction;
        if (above) {
            direction = "ABOVE";
        } else {
            direction = "BELOW";
        }
        PriceAlert alert = PriceAlert.create(direction, username, stock, target, LocalDateTime.now());
        alertMonitor.validate(alert);
        alertDAO.insert(alert);
        alertMonitor.restore(alert);
        return alert;
    }

    public void deleteAlert(PriceAlert alert) throws SQLException {
        alertMonitor.removeAlert(alert);
        alertDAO.delete(alert);
    }

    public AlertMonitor getAlertMonitor() {
        return alertMonitor;
    }

    public CandleHistory getCandleHistory() {
        return candleHistory;
    }

    public HumanTrader login(String username, String password) throws SQLException {
        HumanTrader loaded = userDAO.login(username, password);
        if (loaded == null) {
            return null;
        }
        if (activeTraders.containsKey(username)) {
            return activeTraders.get(username);
        }
        activeTraders.put(username, loaded);
        return loaded;
    }

    public HumanTrader register(String name, String username, String password) throws SQLException {
        HumanTrader trader = userDAO.register(name, username, password, STARTING_CASH);
        activeTraders.put(username, trader);
        return trader;
    }

    public boolean usernameExists(String username) throws SQLException {
        return userDAO.usernameExists(username);
    }

    public MatchingEngine getEngine() {
        return engine;
    }

    public PriceHistory getPriceHistory() {
        return priceHistory;
    }

    public TradeDAO getTradeDAO() {
        return tradeDAO;
    }
}
