package test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import engine.CandleHistory;
import engine.MarketMovers;
import engine.MatchingEngine;
import model.HumanTrader;
import model.LimitOrder;
import model.OrderSide;
import model.Stock;

/**
 * Checks the Market movers lists: top gainers, top losers and most active,
 * each sorted the right way and cut to the right length.
 *
 * Run with:  java -cp "out:lib/*" test.MoversTest     (use ; instead of : on Windows)
 */
public class MoversTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        gainersAndLosers();
        mostActive();

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    /** Make a stock that opened at 100 and now trades at "now". */
    private static Stock stock(String symbol, double now) {
        Stock stock = new Stock(symbol, symbol + " Inc", 100.00);
        stock.setLastPrice(now);
        return stock;
    }

    private static String symbols(List<Stock> list) {
        String text = "";
        for (Stock stock : list) {
            text += stock.getSymbol() + " ";
        }
        return text.trim();
    }

    private static void gainersAndLosers() {
        List<Stock> stocks = new ArrayList<>();
        stocks.add(stock("A", 103));   // +3%
        stocks.add(stock("B", 110));   // +10%
        stocks.add(stock("C", 95));    // -5%
        stocks.add(stock("D", 100));   // unchanged
        stocks.add(stock("E", 101));   // +1%
        stocks.add(stock("F", 80));    // -20%
        stocks.add(stock("G", 99));    // -1%
        stocks.add(stock("H", 107));   // +7%

        List<Stock> gainers = MarketMovers.topGainers(stocks, 5);
        check("gainers: biggest rise first (B H A E)", symbols(gainers).equals("B H A E"));
        check("gainers: a stock that has not moved is not a gainer", !gainers.contains(stocks.get(3)));
        check("gainers: asking for 2 gives the top 2", symbols(MarketMovers.topGainers(stocks, 2)).equals("B H"));

        List<Stock> losers = MarketMovers.topLosers(stocks, 5);
        check("losers: biggest fall first (F C G)", symbols(losers).equals("F C G"));
        check("losers: no rising stock is a loser", !losers.contains(stocks.get(1)));

        List<Stock> flat = new ArrayList<>();
        flat.add(stock("X", 100));
        check("gainers: none when nothing has risen", MarketMovers.topGainers(flat, 5).isEmpty());
        check("losers: none when nothing has fallen", MarketMovers.topLosers(flat, 5).isEmpty());
        check("the original list is not reordered", stocks.get(0).getSymbol().equals("A"));
    }

    private static void mostActive() throws Exception {
        MatchingEngine engine = new MatchingEngine();
        Stock apple = new Stock("AAPL", "Apple", 100.00);
        Stock tesla = new Stock("TSLA", "Tesla", 200.00);
        Stock nvidia = new Stock("NVDA", "Nvidia", 150.00);
        engine.addStock(apple);
        engine.addStock(tesla);
        engine.addStock(nvidia);
        CandleHistory history = new CandleHistory();
        engine.addTradeListener(history);

        HumanTrader seller = new HumanTrader("Seller", "seller", "x", 0);
        seller.addShares("AAPL", 100);
        seller.addShares("TSLA", 100);
        HumanTrader buyer = new HumanTrader("Buyer", "buyer", "x", 1000000);
        trade(engine, seller, buyer, apple, 5, 100.00);
        trade(engine, seller, buyer, tesla, 30, 200.00);
        trade(engine, seller, buyer, apple, 10, 100.00);     // Apple: 15 shares, Tesla: 30

        // An old trade loaded from the database must not count as "this run".
        history.addTrade("NVDA", LocalDateTime.now().minusDays(1), 150.00, 500);

        check("volume: Apple traded 15 shares this run", history.getVolumeThisRun("AAPL") == 15);
        check("volume: Tesla traded 30 shares this run", history.getVolumeThisRun("TSLA") == 30);
        check("volume: trades loaded from the database are not counted", history.getVolumeThisRun("NVDA") == 0);

        List<Stock> active = MarketMovers.mostActive(engine.getStocks(), history, 5);
        check("most active: Tesla then Apple", symbols(active).equals("TSLA AAPL"));
        check("most active: a stock with no trades this run is left out", !active.contains(nvidia));
        check("most active: asking for 1 gives only Tesla",
                symbols(MarketMovers.mostActive(engine.getStocks(), history, 1)).equals("TSLA"));
    }

    private static void trade(MatchingEngine engine, HumanTrader seller, HumanTrader buyer,
                              Stock stock, int quantity, double price) throws Exception {
        engine.placeOrder(new LimitOrder(seller, stock, OrderSide.SELL, quantity, price));
        engine.placeOrder(new LimitOrder(buyer, stock, OrderSide.BUY, quantity, price));
    }

    private static void check(String description, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("PASS  " + description);
        } else {
            failed++;
            System.out.println("FAIL  " + description);
        }
    }
}
