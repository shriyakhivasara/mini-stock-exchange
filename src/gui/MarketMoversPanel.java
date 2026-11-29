package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;

import engine.CandleHistory;
import engine.MarketMovers;
import model.Stock;

/**
 * The "Market movers" tab: three small tables side by side showing the
 * top 5 gainers, the top 5 losers and the 5 most active stocks.
 * Clicking a row switches the whole window to that stock.
 */
public class MarketMoversPanel extends JPanel {

    private static final int HOW_MANY = 5;

    private final List<Stock> stocks;
    private final CandleHistory candleHistory;
    private final StockSelectionListener listener;

    private final MoverTable gainers;
    private final MoverTable losers;
    private final MoverTable active;

    public MarketMoversPanel(List<Stock> stocks, CandleHistory candleHistory, StockSelectionListener listener) {
        this.stocks = stocks;
        this.candleHistory = candleHistory;
        this.listener = listener;

        gainers = new MoverTable("Top gainers", Theme.BUY_GREEN, "Change");
        losers = new MoverTable("Top losers", Theme.SELL_RED, "Change");
        active = new MoverTable("Most active", Theme.HEADER_BLUE, "Shares traded");

        setLayout(new BorderLayout(0, 4));
        setBorder(Theme.padding());
        JPanel tables = new JPanel(new GridLayout(1, 3, 12, 0));
        tables.add(gainers);
        tables.add(losers);
        tables.add(active);
        add(tables, BorderLayout.CENTER);

        JLabel hint = new JLabel("Change is since the program started. Click a stock to open it.");
        hint.setForeground(Theme.MUTED_TEXT);
        add(hint, BorderLayout.SOUTH);

        refresh();
    }

    /** Recalculate the three lists (called every second). */
    public void refresh() {
        gainers.show(MarketMovers.topGainers(stocks, HOW_MANY), false);
        losers.show(MarketMovers.topLosers(stocks, HOW_MANY), false);
        active.show(MarketMovers.mostActive(stocks, candleHistory, HOW_MANY), true);
    }

    /**
     * One titled table. It is an inner class (it uses the outer panel's
     * listener and candle history) because only this panel needs it.
     */
    private class MoverTable extends JPanel {

        private final ReadOnlyTableModel model;
        private final JTable table;
        private List<Stock> shown = new ArrayList<>();

        MoverTable(String title, Color titleColour, String lastColumn) {
            model = new ReadOnlyTableModel(new String[] {"#", "Symbol", "Company", "Price", lastColumn});
            table = new JTable(model);
            table.setRowHeight(22);
            table.getColumnModel().getColumn(0).setMaxWidth(26);
            table.getColumnModel().getColumn(1).setPreferredWidth(60);
            table.getColumnModel().getColumn(2).setPreferredWidth(130);
            if (!"Shares traded".equals(lastColumn)) {
                table.getColumnModel().getColumn(4).setCellRenderer(new SignColourRenderer());
            }
            table.setToolTipText("Click to open this stock");

            table.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent event) {
                    int row = table.rowAtPoint(event.getPoint());
                    if (row >= 0 && row < shown.size()) {
                        listener.stockSelected(shown.get(row));
                    }
                }
            });

            JLabel heading = Theme.heading(title);
            heading.setForeground(titleColour);
            setLayout(new BorderLayout());
            add(heading, BorderLayout.NORTH);
            add(new JScrollPane(table), BorderLayout.CENTER);
        }

        /** Fill the table, keeping the row count fixed so it does not flicker. */
        void show(List<Stock> list, boolean showVolume) {
            shown = list;
            model.setRowCount(0);
            for (int i = 0; i < list.size(); i++) {
                Stock stock = list.get(i);
                String last;
                if (showVolume) {
                    last = String.format("%,d", candleHistory.getVolumeThisRun(stock.getSymbol()));
                } else {
                    last = String.format("%+.2f%%", stock.getChangePercent());
                }
                model.addRow(new Object[] {i + 1, stock.getSymbol(), stock.getName(),
                        Theme.money(stock.getLastPrice()), last});
            }
            if (list.isEmpty()) {
                model.addRow(new Object[] {"", "", "Nothing yet", "", ""});
            }
        }
    }
}
