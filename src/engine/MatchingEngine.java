package engine;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import exceptions.ExchangeException;
import exceptions.InsufficientFundsException;
import exceptions.InsufficientSharesException;
import exceptions.InvalidOrderException;
import model.LimitOrder;
import model.MarketOrder;
import model.Order;
import model.OrderSide;
import model.Stock;
import model.Trade;
import model.Trader;

public class MatchingEngine {
    private static final double TOLERANCE = 0.0001;

    private final Map<String, Stock> stocks = new LinkedHashMap<>();
    private final Map<String, OrderBook> books = new LinkedHashMap<>();
    private final List<Trade> trades = new ArrayList<>();
    private final List<TradeListener> listeners = new ArrayList<>();

    public void addStock(Stock stock) {
        stocks.put(stock.getSymbol(), stock);
        books.put(stock.getSymbol(), new OrderBook(stock));
    }

    public synchronized void addTradeListener(TradeListener listener) {
        listeners.add(listener);
    }

    public synchronized void removeTradeListener(TradeListener listener) {
        listeners.remove(listener);
    }

    public synchronized List<Trade> placeOrder(Order order) throws ExchangeException {
        validate(order);

        OrderBook book = books.get(order.getStock().getSymbol());
        List<Trade> newTrades = new ArrayList<>();

        OrderSide oppositeSide;
        if (order.getSide() == OrderSide.BUY) {
            oppositeSide = OrderSide.SELL;
        } else {
            oppositeSide = OrderSide.BUY;
        }

        while (!order.isFilled()) {
            LimitOrder waiting = book.getBest(oppositeSide);
            if (waiting == null) {
                break;
            }

            double price = waiting.getLimitPrice();
            if (!order.acceptsPrice(price)) {
                break;
            }

            int quantity = Math.min(order.getRemainingQuantity(), waiting.getRemainingQuantity());

            if (order instanceof MarketOrder && order.getSide() == OrderSide.BUY) {
                int affordable = (int) Math.floor((getFreeCash(order.getTrader()) + TOLERANCE) / price);
                quantity = Math.min(quantity, affordable);
                if (quantity == 0) {
                    break;
                }
            }

            Trade trade;
            if (order.getSide() == OrderSide.BUY) {
                trade = executeTrade(order, waiting, quantity, price);
            } else {
                trade = executeTrade(waiting, order, quantity, price);
            }
            newTrades.add(trade);

            if (waiting.isFilled()) {
                book.removeBest(oppositeSide);
            }
        }

        if (!order.isFilled() && order instanceof LimitOrder) {
            book.add((LimitOrder) order);
        }

        return newTrades;
    }

    private Trade executeTrade(Order buyOrder, Order sellOrder, int quantity, double price) {
        Stock stock = buyOrder.getStock();
        Trader buyer = buyOrder.getTrader();
        Trader seller = sellOrder.getTrader();

        Trade trade = new Trade(stock, buyer, seller, quantity, price);

        buyOrder.fill(quantity);
        sellOrder.fill(quantity);

        buyer.deductCash(trade.getValue());
        buyer.addShares(stock.getSymbol(), quantity);
        seller.addCash(trade.getValue());
        seller.removeShares(stock.getSymbol(), quantity);

        stock.setLastPrice(price);
        trades.add(trade);

        for (TradeListener listener : listeners) {
            listener.onTrade(trade);
        }
        return trade;
    }

    private void validate(Order order) throws ExchangeException {
        String symbol = order.getStock().getSymbol();
        Trader trader = order.getTrader();

        if (!books.containsKey(symbol)) {
            throw new InvalidOrderException("Stock " + symbol + " is not listed on this exchange");
        }
        if (order.getQuantity() <= 0) {
            throw new InvalidOrderException("Quantity must be at least 1");
        }

        if (order instanceof LimitOrder) {
            double limitPrice = ((LimitOrder) order).getLimitPrice();
            if (limitPrice <= 0) {
                throw new InvalidOrderException("Price must be greater than 0");
            }
        }

        OrderBook book = books.get(symbol);

        if (order.getSide() == OrderSide.SELL) {
            int freeShares = getFreeShares(trader, symbol);
            if (order.getQuantity() > freeShares) {
                throw new InsufficientSharesException(symbol, order.getQuantity(), freeShares);
            }
            if (order instanceof MarketOrder && book.getBest(OrderSide.BUY) == null) {
                throw new InvalidOrderException("No buyers for " + symbol
                        + " right now, so a market order cannot be filled");
            }
        } else {
            double freeCash = getFreeCash(trader);
            if (order instanceof LimitOrder) {
                double required = order.getQuantity() * ((LimitOrder) order).getLimitPrice();
                if (required > freeCash + TOLERANCE) {
                    throw new InsufficientFundsException(required, freeCash);
                }
            } else {
                LimitOrder bestSell = book.getBest(OrderSide.SELL);
                if (bestSell == null) {
                    throw new InvalidOrderException("No sellers for " + symbol
                            + " right now, so a market order cannot be filled");
                }

                if (bestSell.getLimitPrice() > freeCash + TOLERANCE) {
                    throw new InsufficientFundsException(bestSell.getLimitPrice(), freeCash);
                }
            }
        }
    }

    public synchronized double getFreeCash(Trader trader) {
        double reserved = 0;
        for (OrderBook book : books.values()) {
            for (LimitOrder waiting : book.getOrders(OrderSide.BUY)) {
                if (waiting.getTrader() == trader) {
                    reserved += waiting.getRemainingQuantity() * waiting.getLimitPrice();
                }
            }
        }
        return trader.getCash() - reserved;
    }

    public synchronized int getFreeShares(Trader trader, String symbol) {
        int reserved = 0;
        OrderBook book = books.get(symbol);
        if (book != null) {
            for (LimitOrder waiting : book.getOrders(OrderSide.SELL)) {
                if (waiting.getTrader() == trader) {
                    reserved += waiting.getRemainingQuantity();
                }
            }
        }
        return trader.getSharesOf(symbol) - reserved;
    }

    public List<Stock> getStocks() {
        return new ArrayList<>(stocks.values());
    }

    public Stock getStock(String symbol) {
        return stocks.get(symbol);
    }

    public OrderBook getOrderBook(String symbol) {
        return books.get(symbol);
    }

    public synchronized List<LimitOrder> getWaitingOrders(String symbol, OrderSide side) {
        OrderBook book = books.get(symbol);
        if (book == null) {
            return new ArrayList<>();
        }
        return book.getOrders(side);
    }

    public synchronized int getTradeCount() {
        return trades.size();
    }

    public synchronized List<Trade> getTrades() {
        return new ArrayList<>(trades);
    }
}
