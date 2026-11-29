package model;

public class LimitOrder extends Order {
    private final double limitPrice;

    public LimitOrder(Trader trader, Stock stock, OrderSide side, int quantity, double limitPrice) {
        super(trader, stock, side, quantity);
        this.limitPrice = limitPrice;
    }

    public double getLimitPrice() {
        return limitPrice;
    }

    @Override
    public boolean acceptsPrice(double price) {
        if (getSide() == OrderSide.BUY) {
            return price <= limitPrice;
        } else {
            return price >= limitPrice;
        }
    }

    @Override
    public String getTypeName() {
        return "LIMIT";
    }

    @Override
    public String toString() {
        return super.toString() + " @ " + String.format("%.2f", limitPrice);
    }
}
