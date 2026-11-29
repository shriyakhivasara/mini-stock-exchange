package model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Candle {
    private static final DateTimeFormatter LABEL_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final LocalDateTime start;
    private final double open;
    private double high;
    private double low;
    private double close;
    private int volume;
    private int tradeCount;

    public Candle(LocalDateTime start, double firstPrice, int firstQuantity) {
        this.start = start;
        this.open = firstPrice;
        this.high = firstPrice;
        this.low = firstPrice;
        this.close = firstPrice;
        this.volume = firstQuantity;
        this.tradeCount = 1;
    }

    public void add(double price, int quantity) {
        if (price > high) {
            high = price;
        }
        if (price < low) {
            low = price;
        }
        close = price;
        volume += quantity;
        tradeCount++;
    }

    public boolean isRising() {
        return close >= open;
    }

    public double getChangePercent() {
        return (close - open) / open * 100.0;
    }

    public LocalDateTime getStart() {
        return start;
    }

    public String getStartLabel() {
        return start.format(LABEL_FORMAT);
    }

    public double getOpen() {
        return open;
    }

    public double getHigh() {
        return high;
    }

    public double getLow() {
        return low;
    }

    public double getClose() {
        return close;
    }

    public int getVolume() {
        return volume;
    }

    public int getTradeCount() {
        return tradeCount;
    }
}
