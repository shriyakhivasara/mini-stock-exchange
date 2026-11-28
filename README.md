# Mini Stock Exchange

A paper-trading stock exchange simulator written in Java for the Object Oriented
Programming course project (BITS Pilani, Dubai Campus).

Users log in, place buy and sell orders on 50 of the world's largest companies,
and trade against four bot traders. A matching engine pairs buyers with sellers, and each
stock's price is simply the price of its latest trade.

The company names are real, but everything else is simulated. Starting prices are
round numbers in the region of real share prices; after that, prices move only
through trades made inside this program. No real market data is used.

## Features

- 50 listed companies, the world's largest by market value: Apple, Microsoft,
  Nvidia, Alphabet, Amazon, Meta, Broadcom, TSMC, Tesla, Berkshire Hathaway,
  Saudi Aramco, JPMorgan Chase, Visa, Samsung, Tencent, Toyota, Reliance and more
- Limit and market orders, matched by price-time priority
- Four bot traders on their own threads that keep prices moving
- **Watchlist**: click the star next to any stock to watch it, then tick
  "Watchlist only" to see just those. Saved per user.
- **Search** the market list by symbol or company name
- **Candlestick chart**: a second chart tab. Trades are grouped into 10-second,
  30-second, 1-minute or 1-hour candles showing open, high, low and close (green if the
  price rose, red if it fell), with volume bars underneath. Hover over a candle
  for its exact figures. Earlier trades are rebuilt from the database on start-up.
- **Market movers** tab: top 5 gainers, top 5 losers and the 5 most active stocks,
  updated every second. Click one to open it.
- **Price alerts**: "tell me when Nvidia rises above 220" or "falls below 200".
  A pop-up appears the moment a trade crosses the target. Alerts are saved, keep
  watching after you log out, and alerts that make no sense are refused
- Swing GUI: login, market list, live price chart, order book, order form,
  portfolio, and tabs for your own trades and all market trades
- "My trades and profit": every trade you made, plus per company the average buy
  price, average sell price, profit and profit margin
- Accounts, holdings, prices and every trade saved in a SQLite database
- Trade history export to CSV
- Custom exceptions for invalid orders, insufficient cash and insufficient shares

## How to run

You need JDK 17 or newer. Nothing else has to be installed.

| System | Start the application | Run the tests |
|---|---|---|
| Windows | `run.bat` | `run-tests.bat` |
| macOS / Linux | `./run.sh` | `./run-tests.sh` |

On first run, click **Create account** on the login window. A new account starts
with 100,000 in cash.

### Running from IntelliJ IDEA

1. Open the project folder.
2. Right-click `src` and choose **Mark Directory as > Sources Root**.
3. Right-click `lib/sqlite-jdbc-3.41.2.2.jar` and choose **Add as Library**.
4. Open `src/Main.java` and click the green run arrow.

## Project structure

```
src/
  Main.java      program entry point: builds everything and opens the login window
  model/         the things on an exchange: Order, Trader, Stock, Trade
  engine/        order book, matching engine, trade listener, price history
  exceptions/    the custom exception classes
  data/          SQLite database access (JDBC) and CSV export
  bot/           the computer-controlled trader
  gui/           Swing windows and panels
  test/          tests and a console demo
lib/             the SQLite JDBC driver jar
data/            the database file and exported CSVs (created when you run)
docs/            class guide, and space for the report, diagrams and screenshots
```

`docs/CLASSES.md` lists every class, what it does and which OOP concept it shows.

## Tests

| Test | What it checks | Checks |
|---|---|---|
| `test.EngineTest` | matching rules and every exception | 40 |
| `test.DataTest` | database save and load, the 50 stocks, CSV export, profit calculation | 33 |
| `test.BotTest` | two bots on threads: cash and shares are conserved | 9 |
| `test.AlertTest` | both alert types, alerts set off by real trades, invalid alerts refused, watchlist and alerts saved and reloaded | 35 |
| `test.CandleTest` | open/high/low/close/volume of a candle, grouping trades into periods (10 s to 1 hour), candles from live and saved trades | 28 |
| `test.MoversTest` | top gainers, top losers and most active, each sorted and cut correctly | 14 |

`test.ConsoleDemo` prints a step-by-step walkthrough of the matching engine
without the GUI: `java -cp out test.ConsoleDemo`.

## Build stages

| Stage | What | State |
|---|---|---|
| 1 | Project skeleton and model classes | Done |
| 2 | Order book and matching engine | Done |
| 3 | Custom exceptions and validation | Done |
| 4 | Database (SQLite) and CSV export | Done |
| 5 | Swing GUI | Done |
| 6 | Bot trader and live refresh | Done |
| 7 | Integration, run scripts and documentation | Done |
| 8 | Ten real companies, and the "My trades and profit" tab | Done |
| 9 | 50 companies, watchlist with search, and price alerts | Done |
| 10 | Candlestick chart with volume bars | Done |
| 11 | Market movers tab, and 1-hour candles | Done |

## Team

Shriya Khivasara, Priyadarshini Mandelia, Prisha Gupta

See `PROJECT_PLAN.md` for the plan, scope and timeline.
