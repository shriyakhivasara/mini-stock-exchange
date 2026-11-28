package data;

import java.sql.SQLException;

import engine.AlertListener;
import model.PriceAlert;

/**
 * Saves each alert to the database the moment it goes off, so a
 * triggered alert still shows as triggered after a restart.
 */
public class DatabaseAlertListener implements AlertListener {

    private final AlertDAO alertDAO;

    public DatabaseAlertListener(AlertDAO alertDAO) {
        this.alertDAO = alertDAO;
    }

    @Override
    public void alertTriggered(PriceAlert alert) {
        try {
            alertDAO.markTriggered(alert);
        } catch (SQLException e) {
            System.err.println("Could not save triggered alert: " + e.getMessage());
        }
    }
}
