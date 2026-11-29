package data;

public class TradeRecord {
    private final int id;
    private final String time;
    private final String symbol;
    private final String buyer;
    private final String seller;
    private final String buyerUsername;
    private final String sellerUsername;
    private final int quantity;
    private final double price;

    public TradeRecord(int id, String time, String symbol, String buyer, String seller,
                       String buyerUsername, String sellerUsername, int quantity, double price) {
        this.id = id;
        this.time = time;
        this.symbol = symbol;
        this.buyer = buyer;
        this.seller = seller;
        this.buyerUsername = buyerUsername;
        this.sellerUsername = sellerUsername;
        this.quantity = quantity;
        this.price = price;
    }

    public int getId() {
        return id;
    }

    public String getTime() {
        return time;
    }

    public String getSymbol() {
        return symbol;
    }

    public String getBuyer() {
        return buyer;
    }

    public String getSeller() {
        return seller;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getPrice() {
        return price;
    }

    public double getValue() {
        return quantity * price;
    }

    public boolean wasBoughtBy(String username) {
        return buyerUsername.equals(username);
    }

    public boolean wasSoldBy(String username) {
        return sellerUsername.equals(username);
    }
}
