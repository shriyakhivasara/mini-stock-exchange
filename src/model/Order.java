package model;

public abstract class Order {
    private static int nextId = 1;
    private static long nextSequence = 1;

    private final int id;
    private final Trader trader;
    private final Stock stock;
    private final OrderSide side;
    private final int quantity;
    private int remainingQuantity;
    private final long sequence;

    protected Order(Trader trader, Stock stock, OrderSide side, int quantity) {
        this.id = nextId++;
        this.sequence = nextSequence++;
        this.trader = trader;
        this.stock = stock;
        this.side = side;
        this.quantity = quantity;
        this.remainingQuantity = quantity;
    }

    public abstract boolean acceptsPrice(double price);

    public abstract String getTypeName();

    public void fill(int tradedQuantity) {
        remainingQuantity -= tradedQuantity;
    }

    public boolean isFilled() {
        return remainingQuantity == 0;
    }

    public int getId() {
        return id;
    }

    public Trader getTrader() {
        return trader;
    }

    public Stock getStock() {
        return stock;
    }

    public OrderSide getSide() {
        return side;
    }

    public int getQuantity() {
        return quantity;
    }

    public int getRemainingQuantity() {
        return remainingQuantity;
    }

    public long getSequence() {
        return sequence;
    }

    @Override
    public String toString() {
        return "Order #" + id + " " + getTypeName() + " " + side + " "
                + remainingQuantity + "/" + quantity + " " + stock.getSymbol()
                + " by " + trader.getName();
    }
}
