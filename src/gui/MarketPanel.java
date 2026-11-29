package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableCellRenderer;

import engine.MatchingEngine;
import model.Stock;

public class MarketPanel extends JPanel {
    private static final String STAR_ON = "★";
    private static final String STAR_OFF = "☆";

    private final List<Stock> allStocks;
    private final List<Stock> shownStocks = new ArrayList<>();
    private final Set<String> watchlist;
    private final ExchangeServices services;
    private final String username;
    private final StockSelectionListener listener;

    private final ReadOnlyTableModel model =
            new ReadOnlyTableModel(new String[] {STAR_ON, "Symbol", "Company", "Price", "Change"});
    private final JTable table = new JTable(model);
    private final JTextField searchField = new JTextField();
    private final JCheckBox watchlistOnly = new JCheckBox("Watchlist only");
    private final JButton watchButton = new JButton("Add to watchlist");
    private final JLabel countLabel = new JLabel();

    private boolean rebuilding = false;

    public MarketPanel(MatchingEngine engine, ExchangeServices services, String username,
                       final StockSelectionListener listener) {
        this.allStocks = engine.getStocks();
        this.services = services;
        this.username = username;
        this.listener = listener;
        this.watchlist = loadWatchlist();

        setLayout(new BorderLayout(0, 6));
        setBorder(Theme.padding());
        add(buildTop(), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(buildBottom(), BorderLayout.SOUTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);

        table.getColumnModel().getColumn(0).setMinWidth(30);
        table.getColumnModel().getColumn(0).setMaxWidth(30);
        DefaultTableCellRenderer centred = new DefaultTableCellRenderer();
        centred.setHorizontalAlignment(SwingConstants.CENTER);
        centred.setForeground(new Color(215, 160, 0));
        table.getColumnModel().getColumn(0).setCellRenderer(centred);
        table.getColumnModel().getColumn(1).setPreferredWidth(66);
        table.getColumnModel().getColumn(2).setPreferredWidth(120);
        table.getColumnModel().getColumn(3).setPreferredWidth(70);
        table.getColumnModel().getColumn(4).setPreferredWidth(64);
        table.getColumnModel().getColumn(4).setCellRenderer(new SignColourRenderer());
        table.setToolTipText("Click a row to trade it; click the star to watch it");

        table.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent event) {
                int row = table.getSelectedRow();

                if (!rebuilding && !event.getValueIsAdjusting() && row >= 0) {
                    listener.stockSelected(shownStocks.get(row));
                    updateWatchButton();
                }
            }
        });

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                int row = table.rowAtPoint(event.getPoint());
                int column = table.columnAtPoint(event.getPoint());
                if (row >= 0 && column == 0) {
                    toggleWatch(shownStocks.get(row));
                }
            }
        });

        rebuildRows();
    }

    private Set<String> loadWatchlist() {
        try {
            return services.loadWatchlist(username);
        } catch (SQLException e) {
            System.err.println("Could not load the watchlist: " + e.getMessage());
            return new LinkedHashSet<>();
        }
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
        watchlistOnly.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                rebuildRows();
            }
        });

        JPanel searchRow = new JPanel(new BorderLayout(6, 0));
        searchRow.add(new JLabel("Search"), BorderLayout.WEST);
        searchRow.add(searchField, BorderLayout.CENTER);
        searchRow.add(watchlistOnly, BorderLayout.EAST);

        JPanel top = new JPanel(new BorderLayout(0, 4));
        top.add(Theme.heading("Market"), BorderLayout.NORTH);
        top.add(searchRow, BorderLayout.SOUTH);
        return top;
    }

    private JPanel buildBottom() {
        watchButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                int row = table.getSelectedRow();
                if (row >= 0) {
                    toggleWatch(shownStocks.get(row));
                }
            }
        });
        countLabel.setForeground(Theme.MUTED_TEXT);

        JPanel bottom = new JPanel(new BorderLayout(0, 4));
        bottom.setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 0));
        bottom.add(countLabel, BorderLayout.NORTH);
        bottom.add(watchButton, BorderLayout.SOUTH);
        return bottom;
    }

    private void toggleWatch(Stock stock) {
        boolean nowWatched = !watchlist.contains(stock.getSymbol());
        try {
            services.setWatched(username, stock.getSymbol(), nowWatched);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Could not save the watchlist:\n" + e.getMessage(),
                    "Watchlist", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (nowWatched) {
            watchlist.add(stock.getSymbol());
        } else {
            watchlist.remove(stock.getSymbol());
        }
        rebuildRows();
    }

    private boolean isShown(Stock stock) {
        if (watchlistOnly.isSelected() && !watchlist.contains(stock.getSymbol())) {
            return false;
        }
        String search = searchField.getText().trim().toUpperCase();
        if (search.isEmpty()) {
            return true;
        }
        return stock.getSymbol().toUpperCase().contains(search)
                || stock.getName().toUpperCase().contains(search);
    }

    private void rebuildRows() {
        Stock selected = getSelectedStock();
        rebuilding = true;
        model.setRowCount(0);
        shownStocks.clear();
        for (Stock stock : allStocks) {
            if (isShown(stock)) {
                shownStocks.add(stock);
                model.addRow(new Object[] {star(stock), stock.getSymbol(), stock.getName(), "", ""});
            }
        }
        int index = shownStocks.indexOf(selected);
        if (index >= 0) {
            table.setRowSelectionInterval(index, index);
        }
        rebuilding = false;
        refresh();
        updateWatchButton();
        countLabel.setText("Showing " + shownStocks.size() + " of " + allStocks.size() + " stocks    "
                + STAR_ON + " " + watchlist.size() + " watched");
    }

    private String star(Stock stock) {
        if (watchlist.contains(stock.getSymbol())) {
            return STAR_ON;
        }
        return STAR_OFF;
    }

    private void updateWatchButton() {
        Stock stock = getSelectedStock();
        watchButton.setEnabled(stock != null);
        if (stock != null && watchlist.contains(stock.getSymbol())) {
            watchButton.setText("Remove from watchlist");
        } else {
            watchButton.setText("Add to watchlist");
        }
    }

    private Stock getSelectedStock() {
        int row = table.getSelectedRow();
        if (row >= 0 && row < shownStocks.size()) {
            return shownStocks.get(row);
        }
        return null;
    }

    public void select(Stock stock) {
        if (!shownStocks.contains(stock)) {
            watchlistOnly.setSelected(false);
            searchField.setText("");
            rebuildRows();
        }
        int row = shownStocks.indexOf(stock);
        if (row >= 0) {
            table.setRowSelectionInterval(row, row);
            table.scrollRectToVisible(table.getCellRect(row, 0, true));
        }
    }

    public void selectFirst() {
        if (!shownStocks.isEmpty()) {
            table.setRowSelectionInterval(0, 0);
        }
    }

    public void refresh() {
        for (int row = 0; row < shownStocks.size(); row++) {
            Stock stock = shownStocks.get(row);
            model.setValueAt(star(stock), row, 0);
            model.setValueAt(Theme.money(stock.getLastPrice()), row, 3);
            model.setValueAt(String.format("%+.2f%%", stock.getChangePercent()), row, 4);
        }
    }

    public boolean isWatched(String symbol) {
        return watchlist.contains(symbol);
    }
}
