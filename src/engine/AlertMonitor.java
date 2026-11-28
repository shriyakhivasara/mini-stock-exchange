package engine;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import exceptions.InvalidAlertException;
import model.PriceAlert;
import model.Trade;

/**
 * Watches every trade and sets off any price alert whose condition is met.
 *
 * It is a TradeListener, so the matching engine calls onTrade() after
 * each trade, just as it does for the chart and the database. It keeps
 * every user's alerts (waiting and already triggered) in one list.
 *
 * The methods are synchronized because trades arrive on the bot threads
 * while the GUI thread adds, deletes and reads alerts.
 */
public class AlertMonitor implements TradeListener {

    private final List<PriceAlert> alerts = new ArrayList<>();
    private final List<AlertListener> listeners = new ArrayList<>();

    public synchronized void addAlertListener(AlertListener listener) {
        listeners.add(listener);
    }

    public synchronized void removeAlertListener(AlertListener listener) {
        listeners.remove(listener);
    }

    /**
     * Check that a new alert makes sense, without adding it.
     *
     * @throws InvalidAlertException if the target is not positive, the
     *         condition is already true at the current price, or the user
     *         already has the same alert waiting
     */
    public synchronized void validate(PriceAlert alert) throws InvalidAlertException {
        String symbol = alert.getStock().getSymbol();
        if (alert.getTargetPrice() <= 0) {
            throw new InvalidAlertException("The target price must be more than zero.");
        }
        double now = alert.getStock().getLastPrice();
        if (alert.isTriggeredBy(now)) {
            throw new InvalidAlertException(symbol + " is already at " + String.format("%,.2f", now)
                    + ", so \"" + alert.getConditionText() + " " + String.format("%,.2f", alert.getTargetPrice())
                    + "\" is true now. Pick a target the price has not reached yet.");
        }
        for (PriceAlert other : alerts) {
            boolean same = !other.isTriggered()
                    && other.getUsername().equals(alert.getUsername())
                    && other.getStock() == alert.getStock()
                    && other.getDirection().equals(alert.getDirection())
                    && Math.abs(other.getTargetPrice() - alert.getTargetPrice()) < 0.005;
            if (same) {
                throw new InvalidAlertException("You already have the alert \"" + alert.describe() + "\".");
            }
        }
    }

    /** Validate the alert and start watching it. */
    public synchronized void addAlert(PriceAlert alert) throws InvalidAlertException {
        validate(alert);
        alerts.add(alert);
    }

    /** Put back an alert loaded from the database (no checks: it was valid when made). */
    public synchronized void restore(PriceAlert alert) {
        alerts.add(alert);
    }

    public synchronized void removeAlert(PriceAlert alert) {
        alerts.remove(alert);
    }

    /** A copy of one user's alerts, waiting ones first, then triggered ones. */
    public synchronized List<PriceAlert> getAlertsFor(String username) {
        List<PriceAlert> waiting = new ArrayList<>();
        List<PriceAlert> done = new ArrayList<>();
        for (PriceAlert alert : alerts) {
            if (alert.getUsername().equals(username)) {
                if (alert.isTriggered()) {
                    done.add(alert);
                } else {
                    waiting.add(alert);
                }
            }
        }
        waiting.addAll(done);
        return waiting;
    }

    /** How many alerts are still waiting (all users). */
    public synchronized int countWaiting() {
        int count = 0;
        for (PriceAlert alert : alerts) {
            if (!alert.isTriggered()) {
                count++;
            }
        }
        return count;
    }

    /**
     * Called by the engine after every trade. Any waiting alert on that
     * stock whose condition is now true is marked as triggered, and every
     * AlertListener is told about it.
     */
    @Override
    public void onTrade(Trade trade) {
        List<PriceAlert> fired = new ArrayList<>();
        List<AlertListener> toTell;

        synchronized (this) {
            for (PriceAlert alert : alerts) {
                if (!alert.isTriggered()
                        && alert.getStock() == trade.getStock()
                        && alert.isTriggeredBy(trade.getPrice())) {
                    alert.markTriggered(trade.getPrice(), LocalDateTime.now());
                    fired.add(alert);
                }
            }
            toTell = new ArrayList<>(listeners);
        }

        // Tell the listeners outside the lock, so a slow listener (the
        // database) never holds up the GUI thread reading the alerts.
        for (PriceAlert alert : fired) {
            for (AlertListener listener : toTell) {
                listener.alertTriggered(alert);
            }
        }
    }
}
