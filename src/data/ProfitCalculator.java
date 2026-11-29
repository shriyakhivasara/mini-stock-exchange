package data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ProfitCalculator {
    public List<StockProfit> calculate(List<TradeRecord> records, String username) {
        Map<String, StockProfit> bySymbol = new LinkedHashMap<>();

        for (TradeRecord record : records) {
            StockProfit summary = bySymbol.get(record.getSymbol());
            if (summary == null) {
                summary = new StockProfit(record.getSymbol());
                bySymbol.put(record.getSymbol(), summary);
            }

            if (record.wasBoughtBy(username)) {
                summary.addPurchase(record.getQuantity(), record.getPrice());
            }
            if (record.wasSoldBy(username)) {
                summary.addSale(record.getQuantity(), record.getPrice());
            }
        }
        return new ArrayList<>(bySymbol.values());
    }
}
