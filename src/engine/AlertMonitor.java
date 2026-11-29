package engine;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import exceptions.InvalidAlertException;
import model.PriceAlert;
import model.Trade;

public class AlertMonitor implements TradeListener {
    private final List<PriceAlert> alerts = new ArrayList<>();
    private final List<AlertListener> listeners = new ArrayList<>();

    public synchronized void addAlertListener(AlertListener listener) {
        listeners.add(listener);
    }

    public synchronized void removeAlertListener(AlertListener listener) {
        listeners.remove(listener);
    }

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

    public synchronized void addAlert(PriceAlert alert) throws InvalidAlertException {
        validate(alert);
        alerts.add(alert);
    }

    public synchronized void restore(PriceAlert alert) {
        alerts.add(alert);
    }

    public synchronized void removeAlert(PriceAlert alert) {
        alerts.remove(alert);
    }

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

    public synchronized int countWaiting() {
        int count = 0;
        for (PriceAlert alert : alerts) {
            if (!alert.isTriggered()) {
                count++;
            }
        }
        return count;
    }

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

        for (PriceAlert alert : fired) {
            for (AlertListener listener : toTell) {
                listener.alertTriggered(alert);
            }
        }
    }
}
