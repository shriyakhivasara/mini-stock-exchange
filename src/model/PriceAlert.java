package model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * A request from a user: "tell me when this stock's price crosses a target".
 *
 * PriceAlert is abstract because the test for "has it happened yet?"
 * depends on the kind of alert. Each subclass overrides isTriggeredBy():
 * PriceAboveAlert waits for the price to rise to the target, and
 * PriceBelowAlert waits for it to fall to the target (polymorphism).
 */
public abstract class PriceAlert {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private int id;                        // set when the alert is saved to the database
    private final String username;         // whose alert it is
    private final Stock stock;
    private final double targetPrice;
    private final LocalDateTime created;

    // Filled in when the alert goes off.
    private boolean triggered = false;
    private double triggeredPrice;
    private LocalDateTime triggeredTime;

    protected PriceAlert(String username, Stock stock, double targetPrice, LocalDateTime created) {
        this.username = username;
        this.stock = stock;
        this.targetPrice = targetPrice;
        this.created = created;
    }

    /** True if a trade at this price means the alert should go off. */
    public abstract boolean isTriggeredBy(double price);

    /** Words for the condition, e.g. "rises above". */
    public abstract String getConditionText();

    /** "ABOVE" or "BELOW": the value saved in the database. */
    public abstract String getDirection();

    /**
     * Build the right kind of alert from the word saved in the database.
     * (A small factory method: the caller does not need to know the subclasses.)
     */
    public static PriceAlert create(String direction, String username, Stock stock,
                                    double targetPrice, LocalDateTime created) {
        if ("ABOVE".equals(direction)) {
            return new PriceAboveAlert(username, stock, targetPrice, created);
        }
        return new PriceBelowAlert(username, stock, targetPrice, created);
    }

    /** Called by the alert monitor when a trade sets the alert off. */
    public synchronized void markTriggered(double price, LocalDateTime time) {
        triggered = true;
        triggeredPrice = price;
        triggeredTime = time;
    }

    /** e.g. "AAPL rises above 350.00" */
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

    /** "14:05:32", or "" if the alert has not gone off. */
    public synchronized String getTriggeredTimeText() {
        if (triggeredTime == null) {
            return "";
        }
        return triggeredTime.format(TIME_FORMAT);
    }
}
