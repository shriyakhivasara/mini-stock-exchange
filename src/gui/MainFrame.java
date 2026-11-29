package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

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

public class MainFrame extends JFrame implements TradeListener, StockSelectionListener, AlertListener {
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

    private final Timer refreshTimer;
    private Stock selectedStock;
    private int tradesShown = -1;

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
        add(buildRightSide(), BorderLayout.EAST);
        add(buildBottomTabs(), BorderLayout.SOUTH);

        marketPanel.setPreferredSize(new Dimension(380, 0));

        setSize(1400, 860);
        setMinimumSize(new Dimension(1200, 720));
        setLocationRelativeTo(null);

        engine.addTradeListener(this);
        services.getAlertMonitor().addAlertListener(this);

        refreshTimer = new Timer(1000, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                refreshAll();
            }
        });
        refreshTimer.start();

        marketPanel.selectFirst();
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

    private JPanel buildRightSide() {
        JPanel right = new JPanel(new BorderLayout());
        right.setPreferredSize(new Dimension(310, 0));
        right.add(orderPanel, BorderLayout.NORTH);
        right.add(portfolioPanel, BorderLayout.CENTER);
        return right;
    }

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

        int tradeCount = engine.getTradeCount();
        if (tradeCount != tradesShown) {
            historyPanel.refresh();
            myTradesPanel.refresh();
            tradesShown = tradeCount;
        }
    }

    @Override
    public void onTrade(Trade trade) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                refreshAll();
            }
        });
    }

    @Override
    public void stockSelected(Stock stock) {
        selectedStock = stock;
        orderPanel.setStock(stock);
        alertsPanel.setStock(stock);
        refreshAll();
    }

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
