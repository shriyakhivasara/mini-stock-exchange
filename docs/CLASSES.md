# Class guide

Every class in the project, what it is for, and the main concept it demonstrates.
Use this when drawing the class diagram and writing the implementation section
of the report.

## model

| Class | Purpose | Concept |
|---|---|---|
| `Order` | Abstract request to buy or sell shares | Abstract class |
| `LimitOrder` | Order with a price limit; can wait in the book | Inheritance, overriding |
| `MarketOrder` | Order that takes the best available price | Inheritance, overriding |
| `OrderSide` | BUY or SELL | Enum |
| `Trader` | Abstract account holder with cash and holdings | Abstract class, `HashMap`, `synchronized` |
| `HumanTrader` | A user who logs in | Inheritance |
| `Stock` | A listed company and its last price | Encapsulation |
| `Trade` | A completed deal between a buyer and a seller | Immutable object (`final` fields) |
| `Candle` | One period's open, high, low, close and volume, for the candlestick chart | Encapsulation |
| `PriceAlert` | Abstract "tell me when this price crosses a target"; `create()` builds the right subclass | Abstract class, factory method |
| `PriceAboveAlert` | Goes off when the price rises to the target | Inheritance, overriding |
| `PriceBelowAlert` | Goes off when the price falls to the target | Inheritance, overriding |

## engine

| Class | Purpose | Concept |
|---|---|---|
| `OrderBook` | Waiting orders for one stock, best first | `PriorityQueue`, `Comparator` |
| `MatchingEngine` | Validates orders, matches them, creates trades | Polymorphism, `throws`, `synchronized` |
| `TradeListener` | "Tell me when a trade happens" | Interface |
| `PriceHistory` | Recent prices of each stock, for the chart | Implements an interface |
| `MarketMovers` | Top gainers, top losers and most active stocks | `Collections.sort`, `Comparator` (anonymous classes), snapshot before sorting |
| `CandleHistory` | Remembers every trade and groups them into candles of any length on request; counts shares traded this run | Implements `TradeListener`, private nested class, `synchronized` |
| `AlertMonitor` | Checks every trade against every waiting alert; refuses invalid alerts | Implements `TradeListener`, `synchronized` |
| `AlertListener` | "Tell me when an alert goes off" | Interface |

## exceptions

| Class | Purpose | Concept |
|---|---|---|
| `ExchangeException` | Parent of all exchange errors | Custom checked exception |
| `InvalidOrderException` | Bad quantity, bad price, unknown stock, empty market | Exception hierarchy |
| `InsufficientFundsException` | Not enough free cash to buy | Exception carrying data |
| `InsufficientSharesException` | Not enough free shares to sell | Exception carrying data |
| `InvalidAlertException` | Alert target not positive, already reached, or a duplicate | Exception hierarchy |

## data

| Class | Purpose | Concept |
|---|---|---|
| `DatabaseManager` | Opens the SQLite file, creates the tables, rebuilds an out-of-date file | JDBC connection |
| `UserDAO` | Register, log in, save accounts | `PreparedStatement`, `ResultSet` |
| `StockDAO` | Load the 50 stocks and save prices | JDBC, 2D array of defaults |
| `WatchlistDAO` | Save and load each user's starred stocks | JDBC, `Set` |
| `AlertDAO` | Save, update, delete and load price alerts | JDBC, generated keys |
| `DatabaseAlertListener` | Saves each alert the moment it goes off | Implements an interface |
| `TradeDAO` | Save trades; read market history or one user's history | JDBC, SQL `WHERE` |
| `TradeRecord` | One saved row of the trades table | Plain data class |
| `StockProfit` | One user's buying, selling and profit in one stock | Encapsulated calculation |
| `ProfitCalculator` | Builds a `StockProfit` per company from a user's trades | `LinkedHashMap` |
| `CsvExporter` | Writes trade history to a CSV file | File handling, try-with-resources |
| `DatabaseTradeListener` | Saves each trade as it happens | Implements an interface |

## bot

| Class | Purpose | Concept |
|---|---|---|
| `BotTrader` | Computer trader running on its own thread | Inheritance plus `Runnable`, multithreading |

## gui

| Class | Purpose | Concept |
|---|---|---|
| `LoginFrame` | Log in or create an account | `JFrame`, `ActionListener` |
| `MainFrame` | Main window; arranges and refreshes the panels (line and candlestick chart tabs); shows a pop-up when the user's alert goes off | `BorderLayout`, `JTabbedPane`, implements three interfaces, `invokeLater` |
| `MarketPanel` | List of stocks with price and change; star column for the watchlist, search box, "Watchlist only" filter; `select()` used by Market movers | `JTable`, mouse and document listeners |
| `AlertsPanel` | "Price alerts" tab: set, list and delete alerts | Event handling, `try`/`catch` of custom exceptions |
| `PriceChartPanel` | Line chart of recent prices | Custom painting with `Graphics2D` |
| `MarketMoversPanel` | "Market movers" tab: three tables, click to open a stock | Inner class, `JTable`, mouse listener |
| `CandlestickPanel` | Candlestick chart with volume bars and a hover box | Custom painting with `Graphics2D`, mouse listeners |
| `OrderBookPanel` | Buy and sell orders for the selected stock | `JTable` |
| `OrderPanel` | Form for placing an order | Event handling, `try`/`catch` |
| `PortfolioPanel` | Cash, holdings and total worth | `JTable` |
| `TradeHistoryPanel` | All recent market trades and the CSV export button | `JFileChooser`, exception handling |
| `MyTradesPanel` | The user's own trades and profit per company | `JTable`, uses `ProfitCalculator` |
| `SignColourRenderer` | Colours gains green and losses red in tables | Extending a library class |
| `StockSelectionListener` | "Tell me which stock was clicked" | Interface |
| `ReadOnlyTableModel` | Table model with editing switched off | Extending a library class |
| `ExchangeServices` | Bundle of shared objects passed to each screen | Composition |
| `Theme` | Shared colours, fonts and formatting | Static helpers and constants |

## test

| Class | Purpose |
|---|---|
| `EngineTest` | 40 checks of the matching rules and exceptions |
| `DataTest` | 33 checks of the database, the 50 stocks, CSV and profit code |
| `BotTest` | 9 checks that two bots on threads keep the exchange consistent |
| `AlertTest` | 35 checks of alerts, the alert monitor, the watchlist and their database tables |
| `CandleTest` | 28 checks of candles, grouping trades into periods (up to 1 hour), and rebuilding candles from the database |
| `MoversTest` | 14 checks of top gainers, top losers and most active |
| `ConsoleDemo` | Step-by-step console walkthrough of the engine |

## How the parts connect

```
LoginFrame -> MainFrame -> OrderPanel --placeOrder()--> MatchingEngine <-- BotTrader (own thread)
                                                              |
                                                     onTrade(trade) to every TradeListener
                                                              |
                         +------------------------------------+-----------------------------+
                         |                                    |                             |
                 DatabaseTradeListener                   PriceHistory                   MainFrame
                 (saves to SQLite)                    (feeds the chart)            (redraws the screen)
```
