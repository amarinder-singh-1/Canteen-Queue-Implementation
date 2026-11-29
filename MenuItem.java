public class MenuItem {
    // Students only see a stock number once an item is running low (this many or fewer left)
    public static final int LOW_STOCK_LIMIT = 5;

    private final int id;
    private String name;
    private String category;
    private double price;
    private int prepMinutes;
    private int stock;       // live stock during today's session
    private int dailyStock;  // opening stock for the day (this is what menu.txt stores)

    public MenuItem(int id, String name, String category, double price, int prepMinutes, int stock) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.price = price;
        this.prepMinutes = prepMinutes;
        this.stock = stock;
        this.dailyStock = stock;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public double getPrice() { return price; }
    public int getPrepMinutes() { return prepMinutes; }
    public int getStock() { return stock; }

    // Admin sets today's stock: both the live stock and the saved opening stock change
    public void setOpeningStock(int newStock) {
        this.stock = newStock;
        this.dailyStock = newStock;
    }

    public boolean isAvailable() {
        return stock > 0;
    }

    public boolean isLowStock() {
        return stock > 0 && stock <= LOW_STOCK_LIMIT;
    }

    public void reduceStock(int qty) {
        stock -= qty;
    }

    public void restoreStock(int qty) {
        stock += qty;
    }

    // Used for saving the menu to a text file
    public String toFileLine() {
        return id + "|" + name + "|" + category + "|" + price + "|" + prepMinutes + "|" + dailyStock;
    }
}
