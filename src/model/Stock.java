package model;

public class Stock {
    private final String symbol;
    private final String name;
    private final double openPrice;
    private double lastPrice;

    public Stock(String symbol, String name, double openingPrice) {
        this.symbol = symbol;
        this.name = name;
        this.openPrice = openingPrice;
        this.lastPrice = openingPrice;
    }

    public String getSymbol() {
        return symbol;
    }

    public String getName() {
        return name;
    }

    public double getOpenPrice() {
        return openPrice;
    }

    public synchronized double getLastPrice() {
        return lastPrice;
    }

    public synchronized void setLastPrice(double lastPrice) {
        this.lastPrice = lastPrice;
    }

    public double getChangePercent() {
        return (getLastPrice() - openPrice) / openPrice * 100.0;
    }

    @Override
    public String toString() {
        return symbol + " (" + name + ") @ " + String.format("%.2f", getLastPrice());
    }
}
