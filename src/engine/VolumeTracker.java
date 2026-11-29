package engine;

import java.util.HashMap;
import java.util.Map;

import model.Trade;

/**
 * Counts how many shares of each stock have traded since the program
 * started. The "Most active" table on the Market movers tab uses it.
 *
 * It is a TradeListener, so the engine tells it about every trade.
 * The methods are synchronized because trades arrive from the bot
 * threads while the GUI thread reads the totals.
 */
public class VolumeTracker implements TradeListener {

    // Key = stock symbol, value = shares traded so far this run.
    private final Map<String, Integer> volume = new HashMap<>();

    @Override
    public synchronized void onTrade(Trade trade) {
        String symbol = trade.getStock().getSymbol();
        Integer before = volume.get(symbol);
        if (before == null) {
            before = 0;
        }
        volume.put(symbol, before + trade.getQuantity());
    }

    /** How many shares of this stock have traded since the program started. */
    public synchronized int getVolume(String symbol) {
        Integer shares = volume.get(symbol);
        if (shares == null) {
            return 0;
        }
        return shares;
    }
}
