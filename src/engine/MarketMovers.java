package engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import model.Stock;

/**
 * Works out the lists on the "Market movers" tab:
 *   - top gainers: the stocks that have risen most since the program started
 *   - top losers:  the stocks that have fallen most
 *   - most active: the stocks with the most shares traded
 *
 * Each list is the same stocks sorted a different way. Sorting uses a
 * Comparator: a small object whose compare() method says which of two
 * stocks should come first.
 *
 * The bots keep changing prices while we sort, and Java's sort can fail
 * if the values it compares change half-way through. So each method first
 * copies every stock's number into a map (a snapshot), and the
 * Comparator only reads that map.
 */
public class MarketMovers {

    private MarketMovers() {
        // only static methods, so no objects of this class are needed
    }

    /** The stocks that have risen, biggest rise first, at most "count" of them. */
    public static List<Stock> topGainers(List<Stock> stocks, int count) {
        final Map<Stock, Double> change = new HashMap<>();
        List<Stock> risen = new ArrayList<>();
        for (Stock stock : stocks) {
            double percent = stock.getChangePercent();
            if (percent > 0) {
                change.put(stock, percent);
                risen.add(stock);
            }
        }
        // Biggest change first: compare b with a (the reverse of the normal order).
        Collections.sort(risen, new Comparator<Stock>() {
            @Override
            public int compare(Stock a, Stock b) {
                return Double.compare(change.get(b), change.get(a));
            }
        });
        return firstFew(risen, count);
    }

    /** The stocks that have fallen, biggest fall first, at most "count" of them. */
    public static List<Stock> topLosers(List<Stock> stocks, int count) {
        final Map<Stock, Double> change = new HashMap<>();
        List<Stock> fallen = new ArrayList<>();
        for (Stock stock : stocks) {
            double percent = stock.getChangePercent();
            if (percent < 0) {
                change.put(stock, percent);
                fallen.add(stock);
            }
        }
        // Most negative change first: the normal (smallest first) order.
        Collections.sort(fallen, new Comparator<Stock>() {
            @Override
            public int compare(Stock a, Stock b) {
                return Double.compare(change.get(a), change.get(b));
            }
        });
        return firstFew(fallen, count);
    }

    /** The stocks with the most shares traded this run, at most "count" of them. */
    public static List<Stock> mostActive(List<Stock> stocks, CandleHistory history, int count) {
        final Map<Stock, Integer> volume = new HashMap<>();
        List<Stock> traded = new ArrayList<>();
        for (Stock stock : stocks) {
            int shares = history.getVolumeThisRun(stock.getSymbol());
            if (shares > 0) {
                volume.put(stock, shares);
                traded.add(stock);
            }
        }
        // Most shares first.
        Collections.sort(traded, new Comparator<Stock>() {
            @Override
            public int compare(Stock a, Stock b) {
                return Integer.compare(volume.get(b), volume.get(a));
            }
        });
        return firstFew(traded, count);
    }

    /** The first "count" items of a list (or all of them if there are fewer). */
    private static List<Stock> firstFew(List<Stock> list, int count) {
        List<Stock> result = new ArrayList<>();
        for (int i = 0; i < list.size() && i < count; i++) {
            result.add(list.get(i));
        }
        return result;
    }
}
