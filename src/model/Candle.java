package model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * One candle on a candlestick chart: everything that happened to a
 * stock's price during one period of time (for example 10 seconds).
 *
 *   open   - price of the first trade in the period
 *   high   - highest trade price in the period
 *   low    - lowest trade price in the period
 *   close  - price of the last trade in the period
 *   volume - total number of shares traded in the period
 *
 * The candle is drawn green if the price closed at or above where it
 * opened (it rose), and red if it closed lower (it fell).
 */
public class Candle {

    private static final DateTimeFormatter LABEL_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final LocalDateTime start;    // when the period began
    private final double open;
    private double high;
    private double low;
    private double close;
    private int volume;
    private int tradeCount;

    /** Start a new candle with the first trade of its period. */
    public Candle(LocalDateTime start, double firstPrice, int firstQuantity) {
        this.start = start;
        this.open = firstPrice;
        this.high = firstPrice;
        this.low = firstPrice;
        this.close = firstPrice;
        this.volume = firstQuantity;
        this.tradeCount = 1;
    }

    /** Add a later trade from the same period. */
    public void add(double price, int quantity) {
        if (price > high) {
            high = price;
        }
        if (price < low) {
            low = price;
        }
        close = price;                 // the latest trade is always the close
        volume += quantity;
        tradeCount++;
    }

    /** True if the price ended at or above where it started (a green candle). */
    public boolean isRising() {
        return close >= open;
    }

    /** How much the price moved from open to close, in percent. */
    public double getChangePercent() {
        return (close - open) / open * 100.0;
    }

    public LocalDateTime getStart() {
        return start;
    }

    /** The start time as "14:05:30", for the chart's labels. */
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
