package gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

import exceptions.InvalidAlertException;
import model.PriceAlert;
import model.Stock;

/**
 * The "Price alerts" tab: a form to set an alert, and a table of the
 * user's alerts with their status.
 *
 * An alert that makes no sense (for example "Apple rises above 300"
 * when Apple is already at 340) is refused with InvalidAlertException,
 * and the message is shown to the user.
 */
public class AlertsPanel extends JPanel {

    private static final String RISES = "rises above";
    private static final String FALLS = "falls below";

    private final ExchangeServices services;
    private final String username;

    private final JComboBox<String> stockBox = new JComboBox<>();
    private final JComboBox<String> conditionBox = new JComboBox<>(new String[] {RISES, FALLS});
    private final JTextField targetField = new JTextField(8);
    private final JLabel nowLabel = new JLabel();
    private final ReadOnlyTableModel model = new ReadOnlyTableModel(
            new String[] {"Stock", "Condition", "Target", "Price now", "Status"});
    private final JTable table = new JTable(model);
    private final List<Stock> stocks;
    private List<PriceAlert> shownAlerts = new ArrayList<>();

    public AlertsPanel(ExchangeServices services, String username) {
        this.services = services;
        this.username = username;
        this.stocks = services.getEngine().getStocks();

        for (Stock stock : stocks) {
            stockBox.addItem(stock.getSymbol() + "  " + stock.getName());
        }
        stockBox.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                suggestTarget();
            }
        });
        conditionBox.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                suggestTarget();
            }
        });

        JButton addButton = new JButton("Set alert");
        addButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                addAlert();
            }
        });
        JButton deleteButton = new JButton("Delete selected alert");
        deleteButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                deleteSelected();
            }
        });

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        form.add(new JLabel("Tell me when"));
        form.add(stockBox);
        form.add(conditionBox);
        form.add(targetField);
        form.add(addButton);
        form.add(nowLabel);
        nowLabel.setForeground(Theme.MUTED_TEXT);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        bottom.add(deleteButton);
        JLabel hint = new JLabel("Alerts are saved, and keep watching even after you log out.");
        hint.setForeground(Theme.MUTED_TEXT);
        bottom.add(hint);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(22);
        table.getColumnModel().getColumn(4).setPreferredWidth(220);

        setLayout(new BorderLayout());
        add(form, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        suggestTarget();
        refresh();
    }

    /** Called by MainFrame when the user clicks a stock in the market list. */
    public void setStock(Stock stock) {
        int index = stocks.indexOf(stock);
        if (index >= 0) {
            stockBox.setSelectedIndex(index);    // also calls suggestTarget()
        }
    }

    private Stock getChosenStock() {
        return stocks.get(stockBox.getSelectedIndex());
    }

    /** Fill in a sensible target: 2% above or below the current price. */
    private void suggestTarget() {
        Stock stock = getChosenStock();
        double price = stock.getLastPrice();
        double target;
        if (RISES.equals(conditionBox.getSelectedItem())) {
            target = price * 1.02;
        } else {
            target = price * 0.98;
        }
        targetField.setText(String.format("%.2f", target));
        nowLabel.setText("(now " + Theme.money(price) + ")");
    }

    private void addAlert() {
        Stock stock = getChosenStock();
        boolean above = RISES.equals(conditionBox.getSelectedItem());
        try {
            double target = Double.parseDouble(targetField.getText().trim());
            target = Math.round(target * 100.0) / 100.0;
            PriceAlert alert = services.createAlert(username, stock, above, target);
            refresh();
            JOptionPane.showMessageDialog(this, "Alert set: " + alert.describe()
                    + "\nYou will get a pop-up when it happens.", "Price alert", JOptionPane.INFORMATION_MESSAGE);
        } catch (NumberFormatException e) {
            showError("The target price must be a number, for example 350.00");
        } catch (InvalidAlertException e) {
            showError(e.getMessage());
        } catch (SQLException e) {
            showError("Could not save the alert: " + e.getMessage());
        }
    }

    private void deleteSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            showError("Select an alert in the table first.");
            return;
        }
        try {
            services.deleteAlert(shownAlerts.get(row));
            refresh();
        } catch (SQLException e) {
            showError("Could not delete the alert: " + e.getMessage());
        }
    }

    /** Reload the table from the alert monitor (called every second). */
    public void refresh() {
        List<PriceAlert> alerts = services.getAlertMonitor().getAlertsFor(username);
        int selected = table.getSelectedRow();
        shownAlerts = alerts;
        model.setRowCount(0);
        for (PriceAlert alert : alerts) {
            String status;
            if (alert.isTriggered()) {
                status = "Triggered at " + alert.getTriggeredTimeText()
                        + " (price " + Theme.money(alert.getTriggeredPrice()) + ")";
            } else {
                status = "Watching";
            }
            model.addRow(new Object[] {
                    alert.getStock().getSymbol(),
                    alert.getConditionText(),
                    Theme.money(alert.getTargetPrice()),
                    Theme.money(alert.getStock().getLastPrice()),
                    status});
        }
        if (selected >= 0 && selected < model.getRowCount()) {
            table.setRowSelectionInterval(selected, selected);
        }
        nowLabel.setText("(now " + Theme.money(getChosenStock().getLastPrice()) + ")");
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Alert not set", JOptionPane.ERROR_MESSAGE);
    }
}
