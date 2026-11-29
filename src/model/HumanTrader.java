package model;

public class HumanTrader extends Trader {
    private final String username;
    private final String password;

    public HumanTrader(String name, String username, String password, double startingCash) {
        super(name, startingCash);
        this.username = username;
        this.password = password;
    }

    public String getUsername() {
        return username;
    }

    public boolean checkPassword(String attempt) {
        return password.equals(attempt);
    }

    @Override
    public String getTraderType() {
        return "Human";
    }
}
