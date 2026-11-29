package engine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

import model.LimitOrder;
import model.OrderSide;
import model.Stock;

public class OrderBook {
    private static class BuyComparator implements Comparator<LimitOrder> {
        @Override
        public int compare(LimitOrder a, LimitOrder b) {
            if (a.getLimitPrice() != b.getLimitPrice()) {
                return Double.compare(b.getLimitPrice(), a.getLimitPrice());
            }
            return Long.compare(a.getSequence(), b.getSequence());
        }
    }

    private static class SellComparator implements Comparator<LimitOrder> {
        @Override
        public int compare(LimitOrder a, LimitOrder b) {
            if (a.getLimitPrice() != b.getLimitPrice()) {
                return Double.compare(a.getLimitPrice(), b.getLimitPrice());
            }
            return Long.compare(a.getSequence(), b.getSequence());
        }
    }

    private final Stock stock;
    private final PriorityQueue<LimitOrder> buyOrders = new PriorityQueue<>(new BuyComparator());
    private final PriorityQueue<LimitOrder> sellOrders = new PriorityQueue<>(new SellComparator());

    public OrderBook(Stock stock) {
        this.stock = stock;
    }

    public Stock getStock() {
        return stock;
    }

    public void add(LimitOrder order) {
        if (order.getSide() == OrderSide.BUY) {
            buyOrders.add(order);
        } else {
            sellOrders.add(order);
        }
    }

    public LimitOrder getBest(OrderSide side) {
        if (side == OrderSide.BUY) {
            return buyOrders.peek();
        } else {
            return sellOrders.peek();
        }
    }

    public void removeBest(OrderSide side) {
        if (side == OrderSide.BUY) {
            buyOrders.poll();
        } else {
            sellOrders.poll();
        }
    }

    public List<LimitOrder> getOrders(OrderSide side) {
        List<LimitOrder> list;
        if (side == OrderSide.BUY) {
            list = new ArrayList<>(buyOrders);
            list.sort(new BuyComparator());
        } else {
            list = new ArrayList<>(sellOrders);
            list.sort(new SellComparator());
        }
        return list;
    }
}
