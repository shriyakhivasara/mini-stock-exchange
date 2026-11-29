package model;

import java.time.LocalDateTime;

/** Goes off when the price rises to the target or higher. */
public class PriceAboveAlert extends PriceAlert {

    public PriceAboveAlert(String username, Stock stock, double targetPrice, LocalDateTime created) {
        super(username, stock, targetPrice, created);
    }

    @Override
    public boolean isTriggeredBy(double price) {
        return price >= getTargetPrice();
    }

    @Override
    public String getConditionText() {
        return "rises above";
    }

    @Override
    public String getDirection() {
        return "ABOVE";
    }
}
