package model;

import java.util.HashMap;
import java.util.Map;

public abstract class Trader {
    private static int nextId = 1;

    private final int id;
    private final String name;
    private double cash;

    private final Map<String, Integer> holdings = new HashMap<>();

    protected Trader(String name, double startingCash) {
        this.id = nextId++;
        this.name = name;
        this.cash = startingCash;
    }

    public abstract String getTraderType();

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public synchronized double getCash() {
        return cash;
    }

    public synchronized void addCash(double amount) {
        cash += amount;
    }

    public synchronized void deductCash(double amount) {
        cash -= amount;
    }

    public synchronized int getSharesOf(String symbol) {
        return holdings.getOrDefault(symbol, 0);
    }

    public synchronized void addShares(String symbol, int quantity) {
        holdings.put(symbol, getSharesOf(symbol) + quantity);
    }

    public synchronized void removeShares(String symbol, int quantity) {
        int remaining = getSharesOf(symbol) - quantity;
        if (remaining == 0) {
            holdings.remove(symbol);
        } else {
            holdings.put(symbol, remaining);
        }
    }

    public synchronized Map<String, Integer> getHoldings() {
        return new HashMap<>(holdings);
    }

    @Override
    public String toString() {
        return getTraderType() + " #" + id + " " + name
                + " | cash " + String.format("%.2f", getCash())
                + " | holdings " + getHoldings();
    }
}
