package engine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import model.Stock;
import model.Trade;

public class PriceHistory implements TradeListener {
    private static final int MAX_POINTS = 300;

    private final Map<String, List<Double>> pricesBySymbol = new HashMap<>();

    public synchronized void track(Stock stock) {
        List<Double> prices = new ArrayList<>();
        prices.add(stock.getLastPrice());
        pricesBySymbol.put(stock.getSymbol(), prices);
    }

    @Override
    public synchronized void onTrade(Trade trade) {
        List<Double> prices = pricesBySymbol.get(trade.getStock().getSymbol());
        if (prices == null) {
            return;
        }
        prices.add(trade.getPrice());
        if (prices.size() > MAX_POINTS) {
            prices.remove(0);
        }
    }

    public synchronized List<Double> getPrices(String symbol) {
        List<Double> prices = pricesBySymbol.get(symbol);
        if (prices == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(prices);
    }
}
