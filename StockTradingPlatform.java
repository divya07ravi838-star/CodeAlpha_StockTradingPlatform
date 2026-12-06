import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.InputMismatchException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Scanner;

/**
 * CodeAlpha Java Internship - Task 2: Stock Trading Platform
 *
 * A console-based simulation of a basic stock trading environment.
 * Features: market data display, buy/sell operations, portfolio tracking,
 * performance over time (simulated trading days), transaction history and
 * file-based persistence of the portfolio.
 */
public class StockTradingPlatform {

    private static final double STARTING_CASH = 100000.00;
    private static final String SAVE_FILE = "portfolio.txt";
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ======================= Stock =======================
    static class Stock {
        private final String symbol;
        private final String name;
        private double price;
        private double previousPrice;

        Stock(String symbol, String name, double price) {
            this.symbol = symbol;
            this.name = name;
            this.price = price;
            this.previousPrice = price;
        }

        String getSymbol() { return symbol; }
        String getName() { return name; }
        double getPrice() { return price; }

        void setPrice(double newPrice) {
            this.previousPrice = this.price;
            this.price = newPrice;
        }

        /** Restores a saved price without registering it as a market move. */
        void restorePrice(double savedPrice) {
            this.price = savedPrice;
            this.previousPrice = savedPrice;
        }

        double getChangePercent() {
            if (previousPrice == 0) return 0;
            return ((price - previousPrice) / previousPrice) * 100.0;
        }
    }

    // ======================= Market =======================
    static class Market {
        private final List<Stock> stocks = new ArrayList<>();
        private final Random random = new Random();

        Market() {
            stocks.add(new Stock("TCS", "Tata Consultancy Services", 3850.00));
            stocks.add(new Stock("INFY", "Infosys Ltd", 1620.00));
            stocks.add(new Stock("RELI", "Reliance Industries", 2890.00));
            stocks.add(new Stock("HDFC", "HDFC Bank", 1540.00));
            stocks.add(new Stock("WIPR", "Wipro Ltd", 480.00));
            stocks.add(new Stock("ITC", "ITC Ltd", 435.00));
        }

        List<Stock> getStocks() { return stocks; }

        Stock find(String symbol) {
            for (Stock s : stocks) {
                if (s.getSymbol().equalsIgnoreCase(symbol)) return s;
            }
            return null;
        }

        /** Simulates one trading day: each price moves randomly by up to +/-5%. */
        void simulateDay() {
            for (Stock s : stocks) {
                double change = (random.nextDouble() - 0.5) * 0.10; // -5% to +5%
                double newPrice = s.getPrice() * (1 + change);
                newPrice = Math.max(1.00, Math.round(newPrice * 100.0) / 100.0);
                s.setPrice(newPrice);
            }
        }

        void display() {
            System.out.println("\n==================== MARKET DATA ====================");
            System.out.printf("%-7s %-28s %12s %9s%n", "Symbol", "Company", "Price (Rs.)", "Change");
            System.out.println("-----------------------------------------------------");
            for (Stock s : stocks) {
                System.out.printf("%-7s %-28s %12.2f %8.2f%%%n",
                        s.getSymbol(), s.getName(), s.getPrice(), s.getChangePercent());
            }
            System.out.println("=====================================================");
        }
    }

    // ======================= Transaction =======================
    static class Transaction {
        private final String type; // BUY or SELL
        private final String symbol;
        private final int quantity;
        private final double price;
        private final String time;

        Transaction(String type, String symbol, int quantity, double price, String time) {
            this.type = type;
            this.symbol = symbol;
            this.quantity = quantity;
            this.price = price;
            this.time = time;
        }

        double getTotal() { return quantity * price; }

        String toSaveLine() {
            return "TX|" + type + "|" + symbol + "|" + quantity + "|" + price + "|" + time;
        }

        @Override
        public String toString() {
            return String.format("%-19s %-5s %-7s %5d @ %10.2f = %12.2f",
                    time, type, symbol, quantity, price, getTotal());
        }
    }

    // ======================= Portfolio / User =======================
    static class Portfolio {
        private double cash = STARTING_CASH;
        private final Map<String, Integer> holdings = new LinkedHashMap<>();
        private final Map<String, Double> costBasis = new LinkedHashMap<>(); // total money spent on held shares
        private final List<Transaction> transactions = new ArrayList<>();
        private final List<Double> valueHistory = new ArrayList<>(); // index = trading day

        double getCash() { return cash; }
        Map<String, Integer> getHoldings() { return holdings; }
        List<Transaction> getTransactions() { return transactions; }
        List<Double> getValueHistory() { return valueHistory; }

        double getTotalValue(Market market) {
            double total = cash;
            for (Map.Entry<String, Integer> e : holdings.entrySet()) {
                Stock s = market.find(e.getKey());
                if (s != null) total += e.getValue() * s.getPrice();
            }
            return total;
        }

        String buy(Stock stock, int qty) {
            double cost = qty * stock.getPrice();
            if (cost > cash) {
                return String.format("Insufficient funds. Need Rs.%.2f but have Rs.%.2f.", cost, cash);
            }
            cash -= cost;
            holdings.merge(stock.getSymbol(), qty, Integer::sum);
            costBasis.merge(stock.getSymbol(), cost, Double::sum);
            transactions.add(new Transaction("BUY", stock.getSymbol(), qty, stock.getPrice(),
                    LocalDateTime.now().format(TIME_FMT)));
            return String.format("Bought %d share(s) of %s for Rs.%.2f.", qty, stock.getSymbol(), cost);
        }

        String sell(Stock stock, int qty) {
            int owned = holdings.getOrDefault(stock.getSymbol(), 0);
            if (owned < qty) {
                return "You only own " + owned + " share(s) of " + stock.getSymbol() + ".";
            }
            double proceeds = qty * stock.getPrice();
            double avgCost = costBasis.get(stock.getSymbol()) / owned;
            cash += proceeds;

            int remaining = owned - qty;
            if (remaining == 0) {
                holdings.remove(stock.getSymbol());
                costBasis.remove(stock.getSymbol());
            } else {
                holdings.put(stock.getSymbol(), remaining);
                costBasis.put(stock.getSymbol(), avgCost * remaining);
            }
            transactions.add(new Transaction("SELL", stock.getSymbol(), qty, stock.getPrice(),
                    LocalDateTime.now().format(TIME_FMT)));
            return String.format("Sold %d share(s) of %s for Rs.%.2f.", qty, stock.getSymbol(), proceeds);
        }

        void display(Market market) {
            System.out.println("\n===================== MY PORTFOLIO =====================");
            if (holdings.isEmpty()) {
                System.out.println("You do not own any stocks yet.");
            } else {
                System.out.printf("%-7s %5s %11s %11s %13s %12s%n",
                        "Symbol", "Qty", "Avg Cost", "Price", "Value", "P/L");
                System.out.println("------------------------------------------------------------------");
                for (Map.Entry<String, Integer> e : holdings.entrySet()) {
                    Stock s = market.find(e.getKey());
                    int qty = e.getValue();
                    double avg = costBasis.get(e.getKey()) / qty;
                    double value = qty * s.getPrice();
                    double pl = value - costBasis.get(e.getKey());
                    System.out.printf("%-7s %5d %11.2f %11.2f %13.2f %12.2f%n",
                            e.getKey(), qty, avg, s.getPrice(), value, pl);
                }
            }
            double total = getTotalValue(market);
            double overall = total - STARTING_CASH;
            System.out.println("------------------------------------------------------------------");
            System.out.printf("Cash balance      : Rs.%.2f%n", cash);
            System.out.printf("Total value       : Rs.%.2f%n", total);
            System.out.printf("Overall profit/loss: Rs.%.2f (%.2f%%)%n",
                    overall, (overall / STARTING_CASH) * 100.0);
            System.out.println("==========================================================");
        }

        void displayPerformance() {
            System.out.println("\n============== PORTFOLIO PERFORMANCE OVER TIME ==============");
            System.out.printf("%-6s %16s %14s%n", "Day", "Total Value", "Change");
            System.out.println("-------------------------------------------------------------");
            for (int i = 0; i < valueHistory.size(); i++) {
                double v = valueHistory.get(i);
                String change = (i == 0) ? "-" : String.format("%+.2f", v - valueHistory.get(i - 1));
                System.out.printf("%-6d %16.2f %14s%n", i, v, change);
            }
            System.out.println("=============================================================");
        }

        void displayTransactions() {
            System.out.println("\n===================== TRANSACTION HISTORY =====================");
            if (transactions.isEmpty()) {
                System.out.println("No transactions yet.");
            } else {
                for (Transaction t : transactions) System.out.println(t);
            }
            System.out.println("===============================================================");
        }
    }

    // ======================= File persistence =======================
    private static void savePortfolio(Portfolio p, Market market, int day) {
        try (PrintWriter out = new PrintWriter(new FileWriter(SAVE_FILE))) {
            out.println("DAY|" + day);
            out.println("CASH|" + p.getCash());
            for (Stock s : market.getStocks()) {
                out.println("PRICE|" + s.getSymbol() + "|" + s.getPrice());
            }
            for (Map.Entry<String, Integer> e : p.getHoldings().entrySet()) {
                out.println("HOLD|" + e.getKey() + "|" + e.getValue() + "|" + p.costBasis.get(e.getKey()));
            }
            for (Transaction t : p.getTransactions()) out.println(t.toSaveLine());
            for (double v : p.getValueHistory()) out.println("HIST|" + v);
            System.out.println("Portfolio saved to " + SAVE_FILE);
        } catch (IOException e) {
            System.out.println("Could not save portfolio: " + e.getMessage());
        }
    }

    /** Loads a saved portfolio; returns the saved day number, or 0 if nothing was loaded. */
    private static int loadPortfolio(Portfolio p, Market market) {
        File f = new File(SAVE_FILE);
        if (!f.exists()) return 0;
        int day = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split("\\|");
                switch (parts[0]) {
                    case "DAY":
                        day = Integer.parseInt(parts[1]);
                        break;
                    case "CASH":
                        p.cash = Double.parseDouble(parts[1]);
                        break;
                    case "PRICE": {
                        Stock s = market.find(parts[1]);
                        if (s != null) s.restorePrice(Double.parseDouble(parts[2]));
                        break;
                    }
                    case "HOLD":
                        p.holdings.put(parts[1], Integer.parseInt(parts[2]));
                        p.costBasis.put(parts[1], Double.parseDouble(parts[3]));
                        break;
                    case "TX":
                        p.transactions.add(new Transaction(parts[1], parts[2],
                                Integer.parseInt(parts[3]), Double.parseDouble(parts[4]), parts[5]));
                        break;
                    case "HIST":
                        p.valueHistory.add(Double.parseDouble(parts[1]));
                        break;
                    default:
                        break;
                }
            }
            System.out.println("Previous portfolio loaded from " + SAVE_FILE);
        } catch (IOException | RuntimeException e) {
            System.out.println("Saved file could not be read. Starting fresh. (" + e.getMessage() + ")");
            return -1; // signal to caller to reset
        }
        return day;
    }

    // ======================= Input helpers =======================
    private static final Scanner sc = new Scanner(System.in);

    private static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                int v = sc.nextInt();
                sc.nextLine();
                return v;
            } catch (InputMismatchException e) {
                System.out.println("  Please enter a valid whole number.");
                sc.nextLine();
            }
        }
    }

    private static void tradeFlow(Portfolio portfolio, Market market, boolean isBuy) {
        market.display();
        System.out.print("Enter stock symbol: ");
        Stock stock = market.find(sc.nextLine().trim());
        if (stock == null) {
            System.out.println("  Unknown symbol.");
            return;
        }
        int qty = readInt("Enter quantity: ");
        if (qty <= 0) {
            System.out.println("  Quantity must be greater than zero.");
            return;
        }
        System.out.println("  " + (isBuy ? portfolio.buy(stock, qty) : portfolio.sell(stock, qty)));
    }

    // ======================= Main =======================
    public static void main(String[] args) {
        Market market = new Market();
        Portfolio portfolio = new Portfolio();

        System.out.println("=== Stock Trading Platform ===");
        int day = loadPortfolio(portfolio, market);
        if (day == -1) { // corrupted file: start over with clean objects
            market = new Market();
            portfolio = new Portfolio();
            day = 0;
        }
        if (portfolio.getValueHistory().isEmpty()) {
            portfolio.getValueHistory().add(portfolio.getTotalValue(market)); // day 0
        }
        System.out.printf("Cash available: Rs.%.2f%n", portfolio.getCash());

        boolean running = true;
        while (running) {
            System.out.println("\n1. View market data");
            System.out.println("2. Buy stock");
            System.out.println("3. Sell stock");
            System.out.println("4. View portfolio");
            System.out.println("5. Simulate next trading day");
            System.out.println("6. View performance over time");
            System.out.println("7. View transaction history");
            System.out.println("8. Save and exit");
            int choice = readInt("Choose an option: ");

            switch (choice) {
                case 1: market.display(); break;
                case 2: tradeFlow(portfolio, market, true); break;
                case 3: tradeFlow(portfolio, market, false); break;
                case 4: portfolio.display(market); break;
                case 5:
                    market.simulateDay();
                    day++;
                    portfolio.getValueHistory().add(portfolio.getTotalValue(market));
                    System.out.println("Day " + day + " completed. Prices have changed.");
                    market.display();
                    break;
                case 6: portfolio.displayPerformance(); break;
                case 7: portfolio.displayTransactions(); break;
                case 8:
                    savePortfolio(portfolio, market, day);
                    running = false;
                    System.out.println("Goodbye!");
                    break;
                default:
                    System.out.println("  Invalid option. Choose 1-8.");
            }
        }
        sc.close();
    }
}
