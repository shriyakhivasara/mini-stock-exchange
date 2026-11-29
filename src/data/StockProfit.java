package data;

public class StockProfit {
    private final String symbol;

    private int sharesBought;
    private double moneySpent;
    private int sharesSold;
    private double moneyReceived;

    private int sharesHeld;
    private double costOfSharesHeld;
    private double costOfSharesSold;
    private double profit;

    public StockProfit(String symbol) {
        this.symbol = symbol;
    }

    public void addPurchase(int quantity, double price) {
        sharesBought += quantity;
        moneySpent += quantity * price;

        sharesHeld += quantity;
        costOfSharesHeld += quantity * price;
    }

    public void addSale(int quantity, double price) {
        sharesSold += quantity;
        moneyReceived += quantity * price;

        double averageCost = 0;
        if (sharesHeld > 0) {
            averageCost = costOfSharesHeld / sharesHeld;
        }
        double costOfThisSale = quantity * averageCost;

        profit += quantity * price - costOfThisSale;
        costOfSharesSold += costOfThisSale;

        sharesHeld -= quantity;
        costOfSharesHeld -= costOfThisSale;
    }

    public String getSymbol() {
        return symbol;
    }

    public int getSharesBought() {
        return sharesBought;
    }

    public int getSharesSold() {
        return sharesSold;
    }

    public int getSharesHeld() {
        return sharesHeld;
    }

    public double getAverageBuyPrice() {
        if (sharesBought == 0) {
            return 0;
        }
        return moneySpent / sharesBought;
    }

    public double getAverageSellPrice() {
        if (sharesSold == 0) {
            return 0;
        }
        return moneyReceived / sharesSold;
    }

    public double getProfit() {
        return profit;
    }

    public double getCostOfSharesSold() {
        return costOfSharesSold;
    }

    public double getProfitMarginPercent() {
        if (costOfSharesSold == 0) {
            return 0;
        }
        return profit / costOfSharesSold * 100.0;
    }
}
