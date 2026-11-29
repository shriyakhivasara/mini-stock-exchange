package model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public abstract class PriceAlert {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private int id;
    private final String username;
    private final Stock stock;
    private final double targetPrice;
    private final LocalDateTime created;

    private boolean triggered = false;
    private double triggeredPrice;
    private LocalDateTime triggeredTime;

    protected PriceAlert(String username, Stock stock, double targetPrice, LocalDateTime created) {
        this.username = username;
        this.stock = stock;
        this.targetPrice = targetPrice;
        this.created = created;
    }

    public abstract boolean isTriggeredBy(double price);

    public abstract String getConditionText();

    public abstract String getDirection();

    public static PriceAlert create(String direction, String username, Stock stock,
                                    double targetPrice, LocalDateTime created) {
        if ("ABOVE".equals(direction)) {
            return new PriceAboveAlert(username, stock, targetPrice, created);
        }
        return new PriceBelowAlert(username, stock, targetPrice, created);
    }

    public synchronized void markTriggered(double price, LocalDateTime time) {
        triggered = true;
        triggeredPrice = price;
        triggeredTime = time;
    }

    public String describe() {
        return stock.getSymbol() + " " + getConditionText() + " " + String.format("%,.2f", targetPrice);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public Stock getStock() {
        return stock;
    }

    public double getTargetPrice() {
        return targetPrice;
    }

    public LocalDateTime getCreated() {
        return created;
    }

    public synchronized boolean isTriggered() {
        return triggered;
    }

    public synchronized double getTriggeredPrice() {
        return triggeredPrice;
    }

    public synchronized LocalDateTime getTriggeredTime() {
        return triggeredTime;
    }

    public synchronized String getTriggeredTimeText() {
        if (triggeredTime == null) {
            return "";
        }
        return triggeredTime.format(TIME_FORMAT);
    }
}
