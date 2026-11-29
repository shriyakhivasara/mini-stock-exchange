package gui;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;

import engine.MatchingEngine;
import model.Stock;

/**
 * The list of stocks with their current price and change.
 *
 * - Clicking a row tells the StockSelectionListener which stock was chosen.
 * - The search box narrows the list down by symbol or company name.
 */
public class MarketPanel extends JPanel {

    private final List<Stock> allStocks;
    private final List<Stock> shownStocks = new ArrayList<>();   // the rows currently in the table
    private final StockSelectionListener listener;

    private final ReadOnlyTableModel model =
            new ReadOnlyTableModel(new String[] {"Symbol", "Company", "Price", "Change"});
    private final JTable table = new JTable(model);
    private final JTextField searchField = new JTextField();
    private final JLabel countLabel = new JLabel();

    // true while the table rows are being rebuilt, so the selection
    // listener does not react to the rows disappearing and reappearing
    private boolean rebuilding = false;

    public MarketPanel(MatchingEngine engine, final StockSelectionListener listener) {
        this.allStocks = engine.getStocks();
        this.listener = listener;

        setLayout(new BorderLayout(0, 6));
        setBorder(Theme.padding());
        add(buildTop(), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(buildBottom(), BorderLayout.SOUTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.getColumnModel().getColumn(0).setPreferredWidth(66);
        table.getColumnModel().getColumn(1).setPreferredWidth(130);
        table.getColumnModel().getColumn(2).setPreferredWidth(70);
        table.getColumnModel().getColumn(3).setPreferredWidth(64);
        table.getColumnModel().getColumn(3).setCellRenderer(new SignColourRenderer());
        table.setToolTipText("Click a row to trade that stock");

        table.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent event) {
                int row = table.getSelectedRow();
                // getValueIsAdjusting is true while the mouse is still moving.
                if (!rebuilding && !event.getValueIsAdjusting() && row >= 0) {
                    listener.stockSelected(shownStocks.get(row));
                }
            }
        });


        rebuildRows();
    }

    private JPanel buildTop() {
        searchField.setToolTipText("Type a symbol or company name");
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                rebuildRows();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                rebuildRows();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                rebuildRows();
            }
        });

        JPanel searchRow = new JPanel(new BorderLayout(6, 0));
        searchRow.add(new JLabel("Search"), BorderLayout.WEST);
        searchRow.add(searchField, BorderLayout.CENTER);

        JPanel top = new JPanel(new BorderLayout(0, 4));
        top.add(Theme.heading("Market"), BorderLayout.NORTH);
        top.add(searchRow, BorderLayout.SOUTH);
        return top;
    }

    private JPanel buildBottom() {
        countLabel.setForeground(Theme.MUTED_TEXT);
        JPanel bottom = new JPanel(new BorderLayout(0, 4));
        bottom.setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 0));
        bottom.add(countLabel, BorderLayout.NORTH);
        return bottom;
    }

    /** True if the stock matches the search box. */
    private boolean isShown(Stock stock) {
        String search = searchField.getText().trim().toUpperCase();
        if (search.isEmpty()) {
            return true;
        }
        return stock.getSymbol().toUpperCase().contains(search)
                || stock.getName().toUpperCase().contains(search);
    }

    /**
     * Rebuild the table rows from the filters, keeping the same stock
     * selected if it is still in the list.
     */
    private void rebuildRows() {
        Stock selected = getSelectedStock();
        rebuilding = true;
        model.setRowCount(0);
        shownStocks.clear();
        for (Stock stock : allStocks) {
            if (isShown(stock)) {
                shownStocks.add(stock);
                model.addRow(new Object[] {stock.getSymbol(), stock.getName(), "", ""});
            }
        }
        int index = shownStocks.indexOf(selected);
        if (index >= 0) {
            table.setRowSelectionInterval(index, index);
        }
        rebuilding = false;
        refresh();
        countLabel.setText("Showing " + shownStocks.size() + " of " + allStocks.size() + " stocks");
    }

    private Stock getSelectedStock() {
        int row = table.getSelectedRow();
        if (row >= 0 && row < shownStocks.size()) {
            return shownStocks.get(row);
        }
        return null;
    }

    /**
     * Select a stock from somewhere else (the Market movers tab). If the
     * search box is hiding it, the search is cleared first.
     * Selecting the row tells the listener, just like a click would.
     */
    public void select(Stock stock) {
        if (!shownStocks.contains(stock)) {
            searchField.setText("");          // this rebuilds the rows
        }
        int row = shownStocks.indexOf(stock);
        if (row >= 0) {
            table.setRowSelectionInterval(row, row);
            table.scrollRectToVisible(table.getCellRect(row, 0, true));
        }
    }

    /** Select the first stock (called once when the window opens). */
    public void selectFirst() {
        if (!shownStocks.isEmpty()) {
            table.setRowSelectionInterval(0, 0);
        }
    }

    /** Update the price and change columns in place, keeping the selection. */
    public void refresh() {
        for (int row = 0; row < shownStocks.size(); row++) {
            Stock stock = shownStocks.get(row);
            model.setValueAt(Theme.money(stock.getLastPrice()), row, 2);
            model.setValueAt(String.format("%+.2f%%", stock.getChangePercent()), row, 3);
        }
    }

}
