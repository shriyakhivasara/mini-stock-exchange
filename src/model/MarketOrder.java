package model;

public class MarketOrder extends Order {
    public MarketOrder(Trader trader, Stock stock, OrderSide side, int quantity) {
        super(trader, stock, side, quantity);
    }

    @Override
    public boolean acceptsPrice(double price) {
        return true;
    }

    @Override
    public String getTypeName() {
        return "MARKET";
    }
}
