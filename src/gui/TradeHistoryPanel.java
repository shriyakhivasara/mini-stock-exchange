package gui;

import java.awt.BorderLayout;
import java.sql.SQLException;
import java.util.List;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;

import data.TradeDAO;
import data.TradeRecord;

/**
 * A table of the most recent trades on the exchange, read from the database.
 */
public class TradeHistoryPanel extends JPanel {

    private static final int ROWS_SHOWN = 100;

    private final TradeDAO tradeDAO;
    private final ReadOnlyTableModel model = new ReadOnlyTableModel(
            new String[] {"Time", "Stock", "Buyer", "Seller", "Shares", "Price", "Value"});
    private final JLabel statusLabel = new JLabel(" ");

    public TradeHistoryPanel(TradeDAO tradeDAO) {
        this.tradeDAO = tradeDAO;

        setLayout(new BorderLayout(0, 4));
        setBorder(Theme.padding());

        statusLabel.setForeground(Theme.MUTED_TEXT);

        JPanel top = new JPanel(new BorderLayout(10, 0));
        top.add(Theme.heading("Recent trades"), BorderLayout.WEST);
        top.add(statusLabel, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        JTable table = new JTable(model);
        table.setRowHeight(22);
        table.setRowSelectionAllowed(false);
        add(new JScrollPane(table), BorderLayout.CENTER);

        refresh();
    }

    /** Reload the newest trades from the database. */
    public void refresh() {
        try {
            List<TradeRecord> records = tradeDAO.loadRecent(ROWS_SHOWN);
            model.setRowCount(0);
            for (TradeRecord record : records) {
                model.addRow(new Object[] {
                        record.getTime(),
                        record.getSymbol(),
                        record.getBuyer(),
                        record.getSeller(),
                        record.getQuantity(),
                        Theme.money(record.getPrice()),
                        Theme.money(record.getValue())
                });
            }
        } catch (SQLException e) {
            statusLabel.setText("Could not load trades: " + e.getMessage());
        }
    }
}
