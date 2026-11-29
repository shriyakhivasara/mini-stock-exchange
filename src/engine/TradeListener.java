package engine;

import model.Trade;

public interface TradeListener {
    void onTrade(Trade trade);
}
