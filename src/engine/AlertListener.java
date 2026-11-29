package engine;

import model.PriceAlert;

/**
 * Anything that wants to be told when a price alert goes off.
 * The database code implements it to save the alert, and the main
 * window implements it to show a pop-up to the user.
 */
public interface AlertListener {

    void alertTriggered(PriceAlert alert);
}
