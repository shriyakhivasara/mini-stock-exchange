package engine;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import model.Candle;
import model.Trade;

/**
 * Remembers every trade's time, price and size, and turns them into
 * candles for the candlestick chart.
 *
 * It is a TradeListener, so the engine tells it about each new trade.
 * When the program starts, Main also gives it the trades saved in the
 * database, so the chart shows earlier sessions too.
 *
 * The trades are kept as they are, and candles are built only when the
 * chart asks for them. That way the user can switch between 10-second,
 * 30-second, 1-minute and 1-hour candles at any time.
 *
 * It also counts how many shares of each stock have traded since the
 * program started, for the "Most active" list on the Market movers tab.
 *
 * The methods are synchronized because trades arrive on the bot threads
 * while the chart reads them on the GUI thread.
 */
public class CandleHistory implements TradeListener {

    private static final int MAX_TRADES_PER_STOCK = 20000;   // keeps memory use small

    /** One remembered trade. Only this class needs it, so it is a private nested class. */
    private static class TradePoint {
        final LocalDateTime time;
        final double price;
        final int quantity;

        TradePoint(LocalDateTime time, double price, int quantity) {
            this.time = time;
            this.price = price;
            this.quantity = quantity;
        }
    }

    private final Map<String, List<TradePoint>> tradesBySymbol = new HashMap<>();

    // Shares traded in THIS run only (trades loaded from the database are not counted).
    private final Map<String, Integer> volumeThisRun = new HashMap<>();

    @Override
    public synchronized void onTrade(Trade trade) {
        String symbol = trade.getStock().getSymbol();
        addTrade(symbol, trade.getTime(), trade.getPrice(), trade.getQuantity());
        Integer before = volumeThisRun.get(symbol);
        if (before == null) {
            before = 0;
        }
        volumeThisRun.put(symbol, before + trade.getQuantity());
    }

    /** How many shares of this stock have traded since the program started. */
    public synchronized int getVolumeThisRun(String symbol) {
        Integer volume = volumeThisRun.get(symbol);
        if (volume == null) {
            return 0;
        }
        return volume;
    }

    /** Add a trade, for example one loaded from the database. Trades must be added oldest first. */
    public synchronized void addTrade(String symbol, LocalDateTime time, double price, int quantity) {
        List<TradePoint> trades = tradesBySymbol.get(symbol);
        if (trades == null) {
            trades = new ArrayList<>();
            tradesBySymbol.put(symbol, trades);
        }
        trades.add(new TradePoint(time, price, quantity));
        if (trades.size() > MAX_TRADES_PER_STOCK) {
            trades.remove(0);              // forget the oldest trade
        }
    }

    /**
     * Group one stock's trades into candles.
     *
     * Each trade goes into the period its time falls in. A period starts on
     * a whole multiple of the candle length: with 10-second candles the
     * periods start at :00, :10, :20 and so on. Periods with no trades
     * get no candle.
     *
     * @param seconds    the length of each candle, e.g. 10
     * @param maxCandles only the newest this-many candles are returned
     * @return the candles, oldest first
     */
    public synchronized List<Candle> getCandles(String symbol, int seconds, int maxCandles) {
        List<Candle> candles = new ArrayList<>();
        List<TradePoint> trades = tradesBySymbol.get(symbol);
        if (trades == null) {
            return candles;
        }

        Candle current = null;
        for (TradePoint trade : trades) {
            LocalDateTime periodStart = periodStart(trade.time, seconds);
            if (current != null && current.getStart().equals(periodStart)) {
                current.add(trade.price, trade.quantity);
            } else {
                current = new Candle(periodStart, trade.price, trade.quantity);
                candles.add(current);
            }
        }

        // Keep only the newest candles, so the chart stays readable.
        while (candles.size() > maxCandles) {
            candles.remove(0);
        }
        return candles;
    }

    /**
     * Round a time down to the start of its period.
     * Example with 10-second candles: 14:05:37 becomes 14:05:30.
     */
    public static LocalDateTime periodStart(LocalDateTime time, int seconds) {
        long secondsSince1970 = time.toEpochSecond(ZoneOffset.UTC);
        long start = secondsSince1970 - (secondsSince1970 % seconds);
        return LocalDateTime.ofEpochSecond(start, 0, ZoneOffset.UTC);
    }

    /** How many trades are remembered for one stock. */
    public synchronized int countTrades(String symbol) {
        List<TradePoint> trades = tradesBySymbol.get(symbol);
        if (trades == null) {
            return 0;
        }
        return trades.size();
    }
}
