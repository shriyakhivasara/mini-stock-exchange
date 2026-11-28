package model;

import java.time.LocalDateTime;

/** Goes off when the price falls to the target or lower. */
public class PriceBelowAlert extends PriceAlert {

    public PriceBelowAlert(String username, Stock stock, double targetPrice, LocalDateTime created) {
        super(username, stock, targetPrice, created);
    }

    @Override
    public boolean isTriggeredBy(double price) {
        return price <= getTargetPrice();
    }

    @Override
    public String getConditionText() {
        return "falls below";
    }

    @Override
    public String getDirection() {
        return "BELOW";
    }
}
