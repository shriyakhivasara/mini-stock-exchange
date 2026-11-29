package test;

import java.io.File;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import data.AlertDAO;
import data.DatabaseAlertListener;
import data.DatabaseManager;
import data.StockDAO;
import data.TradeDAO;
import data.UserDAO;
import data.WatchlistDAO;
import engine.AlertListener;
import engine.AlertMonitor;
import engine.MatchingEngine;
import engine.PriceHistory;
import exceptions.InvalidAlertException;
import gui.ExchangeServices;
import model.HumanTrader;
import model.LimitOrder;
import model.OrderSide;
import model.PriceAboveAlert;
import model.PriceAlert;
import model.PriceBelowAlert;
import model.Stock;

/**
 * Checks the watchlist and price alerts: the two kinds of alert, the
 * alert monitor reacting to real trades, invalid alerts being refused,
 * and everything being saved to and loaded from the database.
 *
 * Run with:  java -cp "out:lib/*" test.AlertTest     (use ; instead of : on Windows)
 */
public class AlertTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        alertTypes();
        monitorWithTrades();
        invalidAlerts();
        database();

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    /** The two subclasses decide "has it happened?" differently (polymorphism). */
    private static void alertTypes() {
        Stock apple = new Stock("AAPL", "Apple", 100.00);
        PriceAlert above = new PriceAboveAlert("asha", apple, 110.00, LocalDateTime.now());
        PriceAlert below = new PriceBelowAlert("asha", apple, 90.00, LocalDateTime.now());

        check("above alert: not triggered at 109.99", !above.isTriggeredBy(109.99));
        check("above alert: triggered at exactly 110", above.isTriggeredBy(110.00));
        check("above alert: triggered at 125", above.isTriggeredBy(125.00));
        check("below alert: not triggered at 90.01", !below.isTriggeredBy(90.01));
        check("below alert: triggered at exactly 90", below.isTriggeredBy(90.00));
        check("describe: 'AAPL rises above 110.00'", above.describe().equals("AAPL rises above 110.00"));
        check("factory: ABOVE makes a PriceAboveAlert",
                PriceAlert.create("ABOVE", "asha", apple, 1, LocalDateTime.now()) instanceof PriceAboveAlert);
        check("factory: BELOW makes a PriceBelowAlert",
                PriceAlert.create("BELOW", "asha", apple, 1, LocalDateTime.now()) instanceof PriceBelowAlert);
    }

    /** Real orders through the engine set off the right alerts, once each. */
    private static void monitorWithTrades() throws Exception {
        MatchingEngine engine = new MatchingEngine();
        Stock apple = new Stock("AAPL", "Apple", 100.00);
        Stock tesla = new Stock("TSLA", "Tesla", 200.00);
        engine.addStock(apple);
        engine.addStock(tesla);
        AlertMonitor monitor = new AlertMonitor();
        engine.addTradeListener(monitor);

        final List<PriceAlert> heard = new ArrayList<>();
        monitor.addAlertListener(new AlertListener() {
            @Override
            public void alertTriggered(PriceAlert alert) {
                heard.add(alert);
            }
        });

        PriceAlert appleUp = new PriceAboveAlert("asha", apple, 105.00, LocalDateTime.now());
        PriceAlert appleDown = new PriceBelowAlert("asha", apple, 95.00, LocalDateTime.now());
        PriceAlert teslaUp = new PriceAboveAlert("ravi", tesla, 205.00, LocalDateTime.now());
        monitor.addAlert(appleUp);
        monitor.addAlert(appleDown);
        monitor.addAlert(teslaUp);
        check("monitor: three alerts waiting", monitor.countWaiting() == 3);

        HumanTrader seller = new HumanTrader("Seller", "seller", "x", 0);
        seller.addShares("AAPL", 100);
        HumanTrader buyer = new HumanTrader("Buyer", "buyer", "x", 100000);

        // A trade at 103: nothing should fire.
        engine.placeOrder(new LimitOrder(seller, apple, OrderSide.SELL, 5, 103.00));
        engine.placeOrder(new LimitOrder(buyer, apple, OrderSide.BUY, 5, 103.00));
        check("monitor: a trade at 103 sets off nothing", heard.isEmpty());

        // A trade at 106: only "Apple rises above 105" fires.
        engine.placeOrder(new LimitOrder(seller, apple, OrderSide.SELL, 5, 106.00));
        engine.placeOrder(new LimitOrder(buyer, apple, OrderSide.BUY, 5, 106.00));
        check("monitor: a trade at 106 sets off the 'above 105' alert", heard.size() == 1 && heard.get(0) == appleUp);
        check("monitor: the alert remembers the price it went off at",
                appleUp.isTriggered() && same(appleUp.getTriggeredPrice(), 106.00));
        check("monitor: the 'below 95' alert is still waiting", !appleDown.isTriggered());
        check("monitor: a Tesla alert ignores Apple trades", !teslaUp.isTriggered());

        // Another trade at 107: the same alert must not fire twice.
        engine.placeOrder(new LimitOrder(seller, apple, OrderSide.SELL, 5, 107.00));
        engine.placeOrder(new LimitOrder(buyer, apple, OrderSide.BUY, 5, 107.00));
        check("monitor: an alert goes off only once", heard.size() == 1);

        // A trade at 94: the "below" alert fires.
        engine.placeOrder(new LimitOrder(seller, apple, OrderSide.SELL, 5, 94.00));
        engine.placeOrder(new LimitOrder(buyer, apple, OrderSide.BUY, 5, 94.00));
        check("monitor: a trade at 94 sets off the 'below 95' alert", heard.size() == 2 && appleDown.isTriggered());

        List<PriceAlert> ashas = monitor.getAlertsFor("asha");
        check("monitor: asha sees her two alerts, ravi's is not included", ashas.size() == 2);
        check("monitor: ravi sees one alert, still waiting",
                monitor.getAlertsFor("ravi").size() == 1 && !monitor.getAlertsFor("ravi").get(0).isTriggered());
        monitor.removeAlert(teslaUp);
        check("monitor: a deleted alert is gone", monitor.getAlertsFor("ravi").isEmpty());
    }

    /** Alerts that make no sense are refused with InvalidAlertException. */
    private static void invalidAlerts() throws Exception {
        Stock apple = new Stock("AAPL", "Apple", 100.00);
        AlertMonitor monitor = new AlertMonitor();

        expectRefused(monitor, new PriceAboveAlert("asha", apple, 0, LocalDateTime.now()),
                "more than zero", "a target of 0 is refused");
        expectRefused(monitor, new PriceAboveAlert("asha", apple, 90.00, LocalDateTime.now()),
                "already at 100.00", "'rises above 90' when the price is 100 is refused");
        expectRefused(monitor, new PriceBelowAlert("asha", apple, 120.00, LocalDateTime.now()),
                "already at 100.00", "'falls below 120' when the price is 100 is refused");

        monitor.addAlert(new PriceAboveAlert("asha", apple, 110.00, LocalDateTime.now()));
        expectRefused(monitor, new PriceAboveAlert("asha", apple, 110.00, LocalDateTime.now()),
                "already have", "the same alert twice is refused");
        try {
            monitor.addAlert(new PriceAboveAlert("ravi", apple, 110.00, LocalDateTime.now()));
            check("a different user may set the same alert", true);
        } catch (InvalidAlertException e) {
            check("a different user may set the same alert", false);
        }
    }

    private static void expectRefused(AlertMonitor monitor, PriceAlert alert, String expectedText, String description) {
        try {
            monitor.addAlert(alert);
            check(description, false);
        } catch (InvalidAlertException e) {
            check(description + " (\"" + e.getMessage() + "\")", e.getMessage().contains(expectedText));
        }
    }

    /** Watchlist and alerts are saved, and come back after reopening the database. */
    private static void database() throws Exception {
        File file = File.createTempFile("alerts-test", ".db");
        file.delete();
        DatabaseManager database = new DatabaseManager(file.getPath());
        List<Stock> stocks = new StockDAO(database).loadAll();
        Map<String, Stock> bySymbol = new HashMap<>();
        MatchingEngine engine = new MatchingEngine();
        for (Stock stock : stocks) {
            bySymbol.put(stock.getSymbol(), stock);
            engine.addStock(stock);
        }
        Stock apple = bySymbol.get("AAPL");
        Stock tesla = bySymbol.get("TSLA");

        // Watchlist
        WatchlistDAO watchlistDAO = new WatchlistDAO(database);
        watchlistDAO.add("asha", "AAPL");
        watchlistDAO.add("asha", "NVDA");
        watchlistDAO.add("asha", "AAPL");          // a second time does nothing
        watchlistDAO.add("ravi", "TSLA");
        Set<String> ashaWatch = watchlistDAO.loadFor("asha");
        check("watchlist: asha watches two stocks", ashaWatch.size() == 2 && ashaWatch.contains("NVDA"));
        watchlistDAO.remove("asha", "NVDA");
        check("watchlist: removing a stock works", watchlistDAO.loadFor("asha").size() == 1);
        check("watchlist: each user has their own list", watchlistDAO.loadFor("ravi").contains("TSLA"));

        // Alerts through ExchangeServices, the same way the GUI makes them
        AlertDAO alertDAO = new AlertDAO(database);
        AlertMonitor monitor = new AlertMonitor();
        monitor.addAlertListener(new DatabaseAlertListener(alertDAO));
        engine.addTradeListener(monitor);
        ExchangeServices services = new ExchangeServices(engine, new PriceHistory(), new UserDAO(database),
                new TradeDAO(database), watchlistDAO, alertDAO, monitor, new engine.CandleHistory());

        PriceAlert up = services.createAlert("asha", apple, true, apple.getLastPrice() + 5);
        PriceAlert down = services.createAlert("asha", tesla, false, tesla.getLastPrice() - 5);
        check("save: new alerts get database ids", up.getId() > 0 && down.getId() > up.getId());
        try {
            services.createAlert("asha", apple, true, apple.getLastPrice() - 5);
            check("save: an invalid alert is refused before saving", false);
        } catch (InvalidAlertException e) {
            check("save: an invalid alert is refused before saving", alertDAO.loadAll(bySymbol).size() == 2);
        }

        // Make Apple trade above the target, so the alert goes off and is saved.
        double high = apple.getLastPrice() + 6;
        HumanTrader seller = new HumanTrader("Seller", "seller", "x", 0);
        seller.addShares("AAPL", 10);
        HumanTrader buyer = new HumanTrader("Buyer", "buyer", "x", 1000000);
        engine.placeOrder(new LimitOrder(seller, apple, OrderSide.SELL, 1, high));
        engine.placeOrder(new LimitOrder(buyer, apple, OrderSide.BUY, 1, high));
        check("trigger: the Apple alert went off", up.isTriggered());

        // Reload from the database, as happens when the program restarts.
        List<PriceAlert> reloaded = alertDAO.loadAll(bySymbol);
        PriceAlert reloadedUp = null;
        PriceAlert reloadedDown = null;
        for (PriceAlert alert : reloaded) {
            if (alert.getId() == up.getId()) {
                reloadedUp = alert;
            }
            if (alert.getId() == down.getId()) {
                reloadedDown = alert;
            }
        }
        check("reload: both alerts come back", reloaded.size() == 2 && reloadedUp != null && reloadedDown != null);
        check("reload: the triggered alert is still triggered, with its price",
                reloadedUp.isTriggered() && same(reloadedUp.getTriggeredPrice(), high));
        check("reload: the waiting alert is still waiting, as a 'below' alert",
                !reloadedDown.isTriggered() && reloadedDown instanceof PriceBelowAlert);
        check("reload: alerts point to the real listed stock objects", reloadedDown.getStock() == tesla);

        services.deleteAlert(down);
        check("delete: a deleted alert is removed from the database", alertDAO.loadAll(bySymbol).size() == 1);

        database.close();
        file.delete();
    }

    private static boolean same(double a, double b) {
        return Math.abs(a - b) < 0.0001;
    }

    private static void check(String description, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("PASS  " + description);
        } else {
            failed++;
            System.out.println("FAIL  " + description);
        }
    }
}
