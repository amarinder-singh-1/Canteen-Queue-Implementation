import java.io.*;
import java.util.*;

public final class MenuManager {
    private final Map<Integer, MenuItem> items = new TreeMap<>();
    private int nextId = 1;
    private final String fileName;

    public MenuManager(String fileName) {
        this.fileName = fileName;
        if (!load()) {
            seedDefaultMenu();
            save();
        }
    }

    // ---------- Basic operations ----------

    public MenuItem addItem(String name, String category, double price, int prepMinutes, int stock) {
        MenuItem item = new MenuItem(nextId++, name, category, price, prepMinutes, stock);
        items.put(item.getId(), item);
        return item;
    }

    public MenuItem getItem(int id) {
        return items.get(id);
    }

    public MenuItem findByName(String name) {
        for (MenuItem item : items.values()) {
            if (item.getName().equalsIgnoreCase(name)) return item;
        }
        return null;
    }

    public Collection<MenuItem> getAllItems() {
        return items.values();
    }

    public boolean updateStock(int id, int newStock) {
        MenuItem item = items.get(id);
        if (item == null || newStock < 0) return false;
        item.setOpeningStock(newStock);
        return true;
    }

    public Set<String> getCategories() {
        Set<String> cats = new LinkedHashSet<>();
        for (MenuItem item : items.values()) {
            cats.add(item.getCategory());
        }
        return cats;
    }

    // ---------- Browsing (console) ----------

    // Pass null to show the whole menu, or a category name to filter
    public void displayMenu(String categoryFilter) {
        System.out.println();
        System.out.println("================ TODAY'S MENU ================");
        boolean anyShown = false;
        for (String cat : getCategories()) {
            if (categoryFilter != null && !cat.equalsIgnoreCase(categoryFilter)) continue;
            anyShown = true;
            System.out.println("\n--- " + cat.toUpperCase() + " ---");
            System.out.printf("%-4s %-24s %9s %8s  %s%n", "ID", "Item", "Price", "Prep", "Availability");
            for (MenuItem item : items.values()) {
                if (!item.getCategory().equals(cat)) continue;
                String avail = item.isAvailable() ? item.getStock() + " left" : "SOLD OUT";
                System.out.printf("%-4d %-24s Rs.%6.2f %5d min  %s%n",
                        item.getId(), item.getName(), item.getPrice(), item.getPrepMinutes(), avail);
            }
        }
        if (!anyShown) {
            System.out.println("No items found.");
        }
        System.out.println("==============================================");
    }

    // ---------- File handling ----------

    public void save() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(fileName))) {
            for (MenuItem item : items.values()) {
                pw.println(item.toFileLine());
            }
        } catch (IOException e) {
            System.out.println("Could not save menu: " + e.getMessage());
        }
    }

    private boolean load() {
        File f = new File(fileName);
        if (!f.exists()) return false;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] p = line.split("\\|");
                if (p.length != 6) continue;
                int id = Integer.parseInt(p[0]);
                MenuItem item = new MenuItem(id, p[1], p[2],
                        Double.parseDouble(p[3]), Integer.parseInt(p[4]), Integer.parseInt(p[5]));
                items.put(id, item);
                nextId = Math.max(nextId, id + 1);
            }
        } catch (IOException | NumberFormatException e) {
            System.out.println("Menu file unreadable, loading default menu.");
            items.clear();
            nextId = 1;
            return false;
        }
        return !items.isEmpty();
    }

    // The default sample menu (16 items), created automatically on the first run
    private void seedDefaultMenu() {
        // Breakfast
        addItem("Poha", "Breakfast", 30, 5, 20);
        addItem("Aloo Paratha", "Breakfast", 40, 8, 20);
        addItem("Veg Sandwich", "Breakfast", 35, 6, 25);
        addItem("Idli Sambar", "Breakfast", 40, 6, 20);
        // Meals
        addItem("Rajma Chawal", "Meals", 70, 10, 30);
        addItem("Chole Bhature", "Meals", 80, 12, 25);
        addItem("Veg Thali", "Meals", 100, 15, 20);
        addItem("Veg Biryani", "Meals", 90, 12, 20);
        // Snacks
        addItem("Samosa", "Snacks", 15, 3, 50);
        addItem("French Fries", "Snacks", 50, 7, 30);
        addItem("Veg Burger", "Snacks", 60, 8, 25);
        addItem("Veg Momos", "Snacks", 50, 9, 30);
        // Beverages
        addItem("Masala Chai", "Beverages", 15, 3, 60);
        addItem("Cold Coffee", "Beverages", 50, 4, 30);
        addItem("Lemon Soda", "Beverages", 25, 2, 40);
        addItem("Mango Shake", "Beverages", 60, 5, 25);
    }
}
