package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import java.awt.Toolkit;

import javax.swing.JDialog;
import javax.swing.JOptionPane;

import engine.AlertListener;
import engine.MatchingEngine;
import engine.TradeListener;
import model.HumanTrader;
import model.PriceAlert;
import model.Stock;
import model.Trade;

/**
 * The main trading window. It arranges the panels and keeps them up to date.
 *
 * Layout (BorderLayout):
 *   NORTH  - header with the user's name and a log out button
 *   WEST   - market list
 *   CENTER - price chart (line or candlestick tab) above the order book
 *   EAST   - order form above the portfolio
 *   SOUTH  - four tabs: the user's own trades and profit, market movers,
 *            price alerts, and all market trades
 *
 * It implements three interfaces:
 *   - TradeListener: the engine tells it when a trade happens
 *   - StockSelectionListener: the market list tells it which stock was clicked
 *   - AlertListener: the alert monitor tells it when a price alert goes off
 */
public class MainFrame extends JFrame implements TradeListener, StockSelectionListener, AlertListener {

    // The candle lengths the user can choose, and their size in seconds.
    private static final String[] CANDLE_NAMES = {"10 seconds", "30 seconds", "1 minute", "1 hour"};
    private static final int[] CANDLE_SECONDS = {10, 30, 60, 3600};

    private final ExchangeServices services;
    private final MatchingEngine engine;

    private final MarketPanel marketPanel;
    private final PriceChartPanel chartPanel;
    private final CandlestickPanel candlePanel = new CandlestickPanel();
    private final JComboBox<String> candleLengthBox = new JComboBox<>(CANDLE_NAMES);
    private JTabbedPane chartTabs;
    private final OrderBookPanel orderBookPanel;
    private final OrderPanel orderPanel;
    private final PortfolioPanel portfolioPanel;
    private final TradeHistoryPanel historyPanel;
    private final MyTradesPanel myTradesPanel;
    private final AlertsPanel alertsPanel;
    private final MarketMoversPanel moversPanel;
    private final HumanTrader trader;
    private JTabbedPane bottomTabs;
    private JPanel rightSide;

    private final Timer refreshTimer;
    private Stock selectedStock;
    private int tradesShown = -1;          // trade count when the history table was last loaded

    public MainFrame(ExchangeServices services, HumanTrader trader) {
        super("Mini Stock Exchange");
        this.services = services;
        this.engine = services.getEngine();
        this.trader = trader;

        marketPanel = new MarketPanel(engine, services, trader.getUsername(), this);
        chartPanel = new PriceChartPanel();
        orderBookPanel = new OrderBookPanel(engine);
        orderPanel = new OrderPanel(engine, trader, this);
        portfolioPanel = new PortfolioPanel(engine, trader);
        historyPanel = new TradeHistoryPanel(services.getTradeDAO());
        myTradesPanel = new MyTradesPanel(services.getTradeDAO(), trader);
        alertsPanel = new AlertsPanel(services, trader.getUsername());
        // Clicking a stock on the Market movers tab selects it in the market list,
        // which then updates the chart, order book and order form as usual.
        moversPanel = new MarketMoversPanel(engine.getStocks(), services.getCandleHistory(),
                new StockSelectionListener() {
                    @Override
                    public void stockSelected(Stock stock) {
                        marketPanel.select(stock);
                    }
                });

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        add(buildHeader(trader), BorderLayout.NORTH);
        add(marketPanel, BorderLayout.WEST);
        add(buildCentre(), BorderLayout.CENTER);
        rightSide = buildRightSide();
        add(rightSide, BorderLayout.EAST);
        add(buildBottomTabs(), BorderLayout.SOUTH);

        // Open the window filling the user's screen (without covering the
        // taskbar or dock), whatever size that screen is.
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setBounds(screen);
        setMinimumSize(new Dimension(Math.min(900, screen.width), Math.min(560, screen.height)));
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        fitPanelsToWindow();

        // If the user resizes the window, share out the new space again.
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                fitPanelsToWindow();
            }
        });

        // Ask the engine to call onTrade() on this window, and the alert
        // monitor to call alertTriggered().
        engine.addTradeListener(this);
        services.getAlertMonitor().addAlertListener(this);

        // Orders can join the book without any trade happening, so also
        // refresh once a second. A Swing Timer runs on the GUI thread.
        refreshTimer = new Timer(1000, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                refreshAll();
            }
        });
        refreshTimer.start();

        marketPanel.selectFirst();         // triggers stockSelected()
    }

    private JPanel buildHeader(HumanTrader trader) {
        JLabel title = new JLabel("Mini Stock Exchange");
        title.setFont(Theme.TITLE_FONT);
        title.setForeground(Color.WHITE);

        JLabel user = new JLabel("Logged in as " + trader.getName() + " (" + trader.getUsername() + ")");
        user.setForeground(Color.WHITE);

        JButton logoutButton = new JButton("Log out");
        logoutButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                logOut();
            }
        });

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);
        right.add(user);
        right.add(logoutButton);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.HEADER_BLUE);
        header.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        header.add(title, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JPanel buildCentre() {
        orderBookPanel.setPreferredSize(new Dimension(0, 205));

        // The candlestick tab has a drop-down above the chart for the candle length.
        candleLengthBox.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                refreshAll();
            }
        });
        JPanel candleBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        candleBar.add(new JLabel("Each candle ="));
        candleBar.add(candleLengthBox);
        JLabel hint = new JLabel("Green: price rose.  Red: price fell.  Hover over a candle for its details.");
        hint.setForeground(Theme.MUTED_TEXT);
        candleBar.add(hint);
        JPanel candleView = new JPanel(new BorderLayout());
        candleView.add(candleBar, BorderLayout.NORTH);
        candleView.add(candlePanel, BorderLayout.CENTER);

        chartTabs = new JTabbedPane();
        chartTabs.addTab("Line chart", chartPanel);
        chartTabs.addTab("Candlesticks", candleView);
        chartTabs.addChangeListener(new javax.swing.event.ChangeListener() {
            @Override
            public void stateChanged(javax.swing.event.ChangeEvent event) {
                refreshAll();
            }
        });

        JPanel centre = new JPanel(new BorderLayout(0, 10));
        centre.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));
        centre.add(chartTabs, BorderLayout.CENTER);
        centre.add(orderBookPanel, BorderLayout.SOUTH);
        return centre;
    }

    /** Two tabs sharing the bottom of the window. */
    private JTabbedPane buildBottomTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("My trades and profit", myTradesPanel);
        tabs.addTab("Market movers", moversPanel);
        tabs.addTab("Price alerts", alertsPanel);
        tabs.addTab("All market trades", historyPanel);
        tabs.setPreferredSize(new Dimension(0, 235));
        bottomTabs = tabs;
        return tabs;
    }

    /**
     * Give each side panel a share of the window instead of a fixed size,
     * so the layout looks the same on a small laptop and on a large monitor.
     * The chart in the centre gets whatever space is left.
     */
    private void fitPanelsToWindow() {
        int width = getContentPane().getWidth();
        int height = getContentPane().getHeight();
        if (width <= 0 || height <= 0) {       // not shown yet: use the window size
            width = getWidth();
            height = getHeight();
        }
        marketPanel.setPreferredSize(new Dimension(width * 27 / 100, 0));      // market list
        rightSide.setPreferredSize(new Dimension(width * 22 / 100, 0));        // order form and portfolio
        orderBookPanel.setPreferredSize(new Dimension(0, height * 22 / 100));  // order book
        bottomTabs.setPreferredSize(new Dimension(0, height * 25 / 100));      // bottom tabs
        getContentPane().revalidate();
    }

    private JPanel buildRightSide() {
        JPanel right = new JPanel(new BorderLayout());
        right.setPreferredSize(new Dimension(310, 0));
        right.add(orderPanel, BorderLayout.NORTH);
        right.add(portfolioPanel, BorderLayout.CENTER);
        return right;
    }

    // ---------------------------------------------------------------
    // Keeping the screen up to date
    // ---------------------------------------------------------------

    /** Redraw every panel from the current state of the exchange. */
    public void refreshAll() {
        marketPanel.refresh();
        portfolioPanel.refresh();
        alertsPanel.refresh();
        moversPanel.refresh();
        if (selectedStock != null) {
            chartPanel.setData(selectedStock,
                    services.getPriceHistory().getPrices(selectedStock.getSymbol()));
            int choice = candleLengthBox.getSelectedIndex();
            candlePanel.setData(selectedStock,
                    services.getCandleHistory().getCandles(selectedStock.getSymbol(),
                            CANDLE_SECONDS[choice], CandlestickPanel.MAX_CANDLES),
                    CANDLE_NAMES[choice]);
            orderBookPanel.refresh(selectedStock);
        }

        // Reading the database is slower, so only do it after a new trade.
        int tradeCount = engine.getTradeCount();
        if (tradeCount != tradesShown) {
            historyPanel.refresh();
            myTradesPanel.refresh();
            tradesShown = tradeCount;
        }
    }

    /**
     * Called by the engine after every trade, possibly from the bot's
     * thread. Swing components may only be touched from the GUI thread,
     * so invokeLater() hands the refresh over to that thread.
     */
    @Override
    public void onTrade(Trade trade) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                refreshAll();
            }
        });
    }

    /** Called by MarketPanel when the user clicks a stock. */
    @Override
    public void stockSelected(Stock stock) {
        selectedStock = stock;
        orderPanel.setStock(stock);
        alertsPanel.setStock(stock);
        refreshAll();
    }

    /**
     * Called by the alert monitor, on a bot's thread, when ANY user's alert
     * goes off. Only this user's alerts get a pop-up. The pop-up is not
     * modal, so trading carries on while it is open.
     */
    @Override
    public void alertTriggered(final PriceAlert alert) {
        if (!alert.getUsername().equals(trader.getUsername())) {
            return;
        }
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                Toolkit.getDefaultToolkit().beep();
                String message = "Price alert: " + alert.getStock().getName() + " (" + alert.getStock().getSymbol()
                        + ") " + alert.getConditionText().replace("rises", "rose").replace("falls", "fell")
                        + " " + Theme.money(alert.getTargetPrice())
                        + ".\nIt traded at " + Theme.money(alert.getTriggeredPrice())
                        + " at " + alert.getTriggeredTimeText() + ".";
                JOptionPane pane = new JOptionPane(message, JOptionPane.INFORMATION_MESSAGE);
                JDialog dialog = pane.createDialog(MainFrame.this, "Price alert");
                dialog.setModal(false);
                dialog.setVisible(true);
                bottomTabs.setSelectedComponent(alertsPanel);
                refreshAll();
            }
        });
    }

    private void logOut() {
        refreshTimer.stop();
        engine.removeTradeListener(this);
        services.getAlertMonitor().removeAlertListener(this);
        new LoginFrame(services).setVisible(true);
        dispose();
    }
}
