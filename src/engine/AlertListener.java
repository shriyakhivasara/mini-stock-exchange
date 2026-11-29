package engine;

import model.PriceAlert;

public interface AlertListener {
    void alertTriggered(PriceAlert alert);
}
