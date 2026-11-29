package data;

import java.sql.SQLException;

import engine.TradeListener;
import model.HumanTrader;
import model.Trade;
import model.Trader;

public class DatabaseTradeListener implements TradeListener {
    private final UserDAO userDAO;
    private final StockDAO stockDAO;
    private final TradeDAO tradeDAO;

    public DatabaseTradeListener(UserDAO userDAO, StockDAO stockDAO, TradeDAO tradeDAO) {
        this.userDAO = userDAO;
        this.stockDAO = stockDAO;
        this.tradeDAO = tradeDAO;
    }

    @Override
    public void onTrade(Trade trade) {
        try {
            tradeDAO.save(trade);
            stockDAO.updatePrice(trade.getStock());
            saveIfHuman(trade.getBuyer());
            saveIfHuman(trade.getSeller());
        } catch (SQLException e) {
            System.err.println("Could not save trade to the database: " + e.getMessage());
        }
    }

    private void saveIfHuman(Trader trader) throws SQLException {
        if (trader instanceof HumanTrader) {
            userDAO.save((HumanTrader) trader);
        }
    }
}
