package engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import model.Stock;

public class MarketMovers {
    private MarketMovers() {
    }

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

        Collections.sort(risen, new Comparator<Stock>() {
            @Override
            public int compare(Stock a, Stock b) {
                return Double.compare(change.get(b), change.get(a));
            }
        });
        return firstFew(risen, count);
    }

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

        Collections.sort(fallen, new Comparator<Stock>() {
            @Override
            public int compare(Stock a, Stock b) {
                return Double.compare(change.get(a), change.get(b));
            }
        });
        return firstFew(fallen, count);
    }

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

        Collections.sort(traded, new Comparator<Stock>() {
            @Override
            public int compare(Stock a, Stock b) {
                return Integer.compare(volume.get(b), volume.get(a));
            }
        });
        return firstFew(traded, count);
    }

    private static List<Stock> firstFew(List<Stock> list, int count) {
        List<Stock> result = new ArrayList<>();
        for (int i = 0; i < list.size() && i < count; i++) {
            result.add(list.get(i));
        }
        return result;
    }
}
