package bot;

import java.util.List;
import java.util.Random;

import engine.MatchingEngine;
import exceptions.ExchangeException;
import model.LimitOrder;
import model.MarketOrder;
import model.OrderSide;
import model.Stock;
import model.Trader;

public class BotTrader extends Trader implements Runnable {
    private static final double STARTING_CASH = 10000000.00;
    private static final int STARTING_SHARES = 10000;

    private static final int ORDERS_PER_SIDE = 3;
    private static final double NEAR_PRICE = 0.03;
    private static final double MARKET_ORDER_CHANCE = 0.6;

    private final MatchingEngine engine;
    private final int delayMillis;
    private final Random random = new Random();

    private volatile boolean running = true;

    public BotTrader(String name, MatchingEngine engine, int delayMillis) {
        super(name, STARTING_CASH);
        this.engine = engine;
        this.delayMillis = delayMillis;

        for (Stock stock : engine.getStocks()) {
            addShares(stock.getSymbol(), STARTING_SHARES);
        }
    }

    @Override
    public String getTraderType() {
        return "Bot";
    }

    @Override
    public void run() {
        while (running) {
            try {
                Thread.sleep(delayMillis + random.nextInt(delayMillis));
            } catch (InterruptedException e) {
                break;
            }
            act();
        }
    }

    public void stop() {
        running = false;
    }

    private void act() {
        List<Stock> stocks = engine.getStocks();
        Stock stock = stocks.get(random.nextInt(stocks.size()));

        try {
            keepOrdersNearPrice(stock);
            if (random.nextDouble() < MARKET_ORDER_CHANCE) {
                placeMarketOrder(stock);
            }
        } catch (ExchangeException e) {
        }
    }

    private void keepOrdersNearPrice(Stock stock) throws ExchangeException {
        double price = stock.getLastPrice();

        if (countOwnOrdersNear(stock, OrderSide.SELL, price) < ORDERS_PER_SIDE) {
            double sellPrice = roundToCents(price * (1.002 + random.nextDouble() * 0.013));
            sellPrice = Math.max(sellPrice, price + 0.01);
            engine.placeOrder(new LimitOrder(this, stock, OrderSide.SELL, randomQuantity(5, 25), sellPrice));
        }

        if (countOwnOrdersNear(stock, OrderSide.BUY, price) < ORDERS_PER_SIDE) {
            double buyPrice = roundToCents(price * (0.998 - random.nextDouble() * 0.013));
            buyPrice = Math.min(buyPrice, price - 0.01);
            if (buyPrice > 0) {
                engine.placeOrder(new LimitOrder(this, stock, OrderSide.BUY, randomQuantity(5, 25), buyPrice));
            }
        }
    }

    private int countOwnOrdersNear(Stock stock, OrderSide side, double price) {
        int count = 0;
        for (LimitOrder order : engine.getWaitingOrders(stock.getSymbol(), side)) {
            boolean isNear = Math.abs(order.getLimitPrice() - price) <= price * NEAR_PRICE;
            if (order.getTrader() == this && isNear) {
                count++;
            }
        }
        return count;
    }

    private void placeMarketOrder(Stock stock) throws ExchangeException {
        OrderSide side;
        OrderSide oppositeSide;
        if (random.nextBoolean()) {
            side = OrderSide.BUY;
            oppositeSide = OrderSide.SELL;
        } else {
            side = OrderSide.SELL;
            oppositeSide = OrderSide.BUY;
        }

        List<LimitOrder> waiting = engine.getWaitingOrders(stock.getSymbol(), oppositeSide);
        if (waiting.isEmpty()) {
            return;
        }
        if (waiting.get(0).getTrader() == this) {
            return;
        }
        engine.placeOrder(new MarketOrder(this, stock, side, randomQuantity(1, 10)));
    }

    private int randomQuantity(int low, int high) {
        return low + random.nextInt(high - low + 1);
    }

    private double roundToCents(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
