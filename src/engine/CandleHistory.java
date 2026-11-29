package engine;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import model.Candle;
import model.Trade;

public class CandleHistory implements TradeListener {
    private static final int MAX_TRADES_PER_STOCK = 20000;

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

    public synchronized int getVolumeThisRun(String symbol) {
        Integer volume = volumeThisRun.get(symbol);
        if (volume == null) {
            return 0;
        }
        return volume;
    }

    public synchronized void addTrade(String symbol, LocalDateTime time, double price, int quantity) {
        List<TradePoint> trades = tradesBySymbol.get(symbol);
        if (trades == null) {
            trades = new ArrayList<>();
            tradesBySymbol.put(symbol, trades);
        }
        trades.add(new TradePoint(time, price, quantity));
        if (trades.size() > MAX_TRADES_PER_STOCK) {
            trades.remove(0);
        }
    }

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

        while (candles.size() > maxCandles) {
            candles.remove(0);
        }
        return candles;
    }

    public static LocalDateTime periodStart(LocalDateTime time, int seconds) {
        long secondsSince1970 = time.toEpochSecond(ZoneOffset.UTC);
        long start = secondsSince1970 - (secondsSince1970 % seconds);
        return LocalDateTime.ofEpochSecond(start, 0, ZoneOffset.UTC);
    }

    public synchronized int countTrades(String symbol) {
        List<TradePoint> trades = tradesBySymbol.get(symbol);
        if (trades == null) {
            return 0;
        }
        return trades.size();
    }
}
