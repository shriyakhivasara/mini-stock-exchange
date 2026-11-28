package test;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import data.DatabaseManager;
import data.TradeDAO;
import data.TradeRecord;
import engine.CandleHistory;
import engine.MatchingEngine;
import model.Candle;
import model.HumanTrader;
import model.LimitOrder;
import model.OrderSide;
import model.Stock;
import model.Trade;

/**
 * Checks the candlestick data: one candle's open, high, low, close and
 * volume; trades grouped into the right periods; switching the candle
 * length; real trades from the engine; and candles rebuilt from trades
 * saved in the database.
 *
 * Run with:  java -cp "out:lib/*" test.CandleTest     (use ; instead of : on Windows)
 */
public class CandleTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        oneCandle();
        periods();
        grouping();
        liveTrades();
        fromDatabase();

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static LocalDateTime at(String time) {
        return LocalDateTime.parse("2026-11-28T" + time);
    }

    /** Open, high, low, close and volume of a single candle. */
    private static void oneCandle() {
        Candle candle = new Candle(at("14:05:30"), 100.00, 10);
        candle.add(104.00, 5);
        candle.add(97.00, 20);
        candle.add(102.00, 15);

        check("candle: open is the first trade's price", same(candle.getOpen(), 100.00));
        check("candle: high is the highest price", same(candle.getHigh(), 104.00));
        check("candle: low is the lowest price", same(candle.getLow(), 97.00));
        check("candle: close is the last trade's price", same(candle.getClose(), 102.00));
        check("candle: volume adds up the shares (10+5+20+15 = 50)", candle.getVolume() == 50);
        check("candle: four trades counted", candle.getTradeCount() == 4);
        check("candle: closing above the open is a rising (green) candle", candle.isRising());
        check("candle: change is +2%", same(candle.getChangePercent(), 2.0));
        check("candle: label shows the start time", candle.getStartLabel().equals("14:05:30"));

        Candle falling = new Candle(at("14:05:40"), 100.00, 1);
        falling.add(95.00, 1);
        check("candle: closing below the open is a falling (red) candle", !falling.isRising());
    }

    /** Times are rounded down to the start of their period. */
    private static void periods() {
        check("period: 14:05:37 with 10 s candles starts at 14:05:30",
                CandleHistory.periodStart(at("14:05:37"), 10).equals(at("14:05:30")));
        check("period: 14:05:30 exactly stays 14:05:30",
                CandleHistory.periodStart(at("14:05:30"), 10).equals(at("14:05:30")));
        check("period: 14:05:59 with 30 s candles starts at 14:05:30",
                CandleHistory.periodStart(at("14:05:59"), 30).equals(at("14:05:30")));
        check("period: 14:05:59 with 1 min candles starts at 14:05:00",
                CandleHistory.periodStart(at("14:05:59"), 60).equals(at("14:05:00")));
        check("period: 14:59:59 with 1 hour candles starts at 14:00:00",
                CandleHistory.periodStart(at("14:59:59"), 3600).equals(at("14:00:00")));
    }

    /** Trades are grouped into the right candles for each candle length. */
    private static void grouping() {
        CandleHistory history = new CandleHistory();
        history.addTrade("AAPL", at("14:00:01"), 100.00, 10);
        history.addTrade("AAPL", at("14:00:05"), 103.00, 5);
        history.addTrade("AAPL", at("14:00:09"), 101.00, 5);   // first 10 s period
        history.addTrade("AAPL", at("14:00:12"), 99.00, 8);    // second period
        history.addTrade("AAPL", at("14:00:45"), 105.00, 2);   // a later period (with gaps before it)
        history.addTrade("TSLA", at("14:00:02"), 200.00, 1);   // another stock

        List<Candle> tenSeconds = history.getCandles("AAPL", 10, 60);
        check("grouping: 10 s candles -> 3 candles (empty periods get none)", tenSeconds.size() == 3);
        Candle first = tenSeconds.get(0);
        check("grouping: first candle is 100 / 103 / 100 / 101, volume 20",
                same(first.getOpen(), 100) && same(first.getHigh(), 103) && same(first.getLow(), 100)
                        && same(first.getClose(), 101) && first.getVolume() == 20);
        check("grouping: second candle starts at 14:00:10", tenSeconds.get(1).getStart().equals(at("14:00:10")));

        List<Candle> oneMinute = history.getCandles("AAPL", 60, 60);
        check("grouping: 1 min candles -> all five trades in one candle",
                oneMinute.size() == 1 && oneMinute.get(0).getTradeCount() == 5);
        check("grouping: that candle's high is 105 and low is 99",
                same(oneMinute.get(0).getHigh(), 105) && same(oneMinute.get(0).getLow(), 99));

        history.addTrade("AAPL", at("15:10:00"), 98.00, 4);    // the next hour
        List<Candle> hourly = history.getCandles("AAPL", 3600, 60);
        check("grouping: 1 hour candles -> one for 14:00 and one for 15:00",
                hourly.size() == 2 && hourly.get(0).getTradeCount() == 5 && hourly.get(1).getStart().equals(at("15:00:00")));

        check("grouping: Tesla's trade is not mixed into Apple", history.getCandles("TSLA", 10, 60).size() == 1);
        check("grouping: a stock with no trades has no candles", history.getCandles("NVDA", 10, 60).isEmpty());

        List<Candle> newestTwo = history.getCandles("AAPL", 10, 2);
        check("grouping: asking for 2 candles gives the newest two",
                newestTwo.size() == 2 && newestTwo.get(1).getStart().equals(at("15:10:00")));
    }

    /** Real trades from the matching engine reach the candle history. */
    private static void liveTrades() throws Exception {
        MatchingEngine engine = new MatchingEngine();
        Stock apple = new Stock("AAPL", "Apple", 100.00);
        engine.addStock(apple);
        CandleHistory history = new CandleHistory();
        engine.addTradeListener(history);

        HumanTrader seller = new HumanTrader("Seller", "seller", "x", 0);
        seller.addShares("AAPL", 100);
        HumanTrader buyer = new HumanTrader("Buyer", "buyer", "x", 100000);
        engine.placeOrder(new LimitOrder(seller, apple, OrderSide.SELL, 10, 101.00));
        List<Trade> trades = engine.placeOrder(new LimitOrder(buyer, apple, OrderSide.BUY, 4, 101.00));
        engine.placeOrder(new LimitOrder(buyer, apple, OrderSide.BUY, 6, 101.00));

        check("live: the engine's trades are remembered", trades.size() == 1 && history.countTrades("AAPL") == 2);
        List<Candle> candles = history.getCandles("AAPL", 60, 60);
        int volume = 0;
        for (Candle candle : candles) {
            volume += candle.getVolume();
        }
        check("live: the candles hold all 10 shares traded", volume == 10);
    }

    /** Trades saved in the database can be turned back into candles, as Main does on start-up. */
    private static void fromDatabase() throws Exception {
        File file = File.createTempFile("candles-test", ".db");
        file.delete();
        DatabaseManager database = new DatabaseManager(file.getPath());
        TradeDAO tradeDAO = new TradeDAO(database);

        Stock apple = new Stock("AAPL", "Apple", 100.00);
        HumanTrader seller = new HumanTrader("Seller", "seller", "x", 0);
        HumanTrader buyer = new HumanTrader("Buyer", "buyer", "x", 0);
        tradeDAO.save(new Trade(apple, buyer, seller, 3, 100.50));
        tradeDAO.save(new Trade(apple, buyer, seller, 7, 101.25));

        CandleHistory history = new CandleHistory();
        DateTimeFormatter format = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        for (TradeRecord record : tradeDAO.loadAll()) {
            history.addTrade(record.getSymbol(), LocalDateTime.parse(record.getTime(), format),
                    record.getPrice(), record.getQuantity());
        }
        List<Candle> candles = history.getCandles("AAPL", 60, 60);
        int volume = 0;
        double lastClose = 0;
        for (Candle candle : candles) {
            volume += candle.getVolume();
            lastClose = candle.getClose();
        }
        check("database: saved trades are rebuilt into candles", !candles.isEmpty() && volume == 10);
        check("database: the last candle closes at the last saved price", same(lastClose, 101.25));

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
