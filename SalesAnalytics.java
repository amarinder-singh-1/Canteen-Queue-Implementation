import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class SalesAnalytics {
    private final OrderManager orders;

    // Orders that belong to a day that has already been closed. They are ignored by every
    // figure below, so "Start new day" gives a clean graph without touching the kitchen queue.
    private final Set<Integer> closedTokens = new HashSet<>();
    private LocalDateTime dayStart = LocalDateTime.now();

    public SalesAnalytics(OrderManager orders) {
        this.orders = orders;
    }

    // ---------- day handling ----------

    public LocalDateTime getDayStart() {
        return dayStart;
    }

    public boolean isClosed(Order o) {
        return closedTokens.contains(o.getToken());
    }

    // Orders that count for the current day
    public List<Order> getCurrentOrders() {
        List<Order> list = new ArrayList<>();
        for (Order o : orders.getAllOrders()) {
            if (!closedTokens.contains(o.getToken())) list.add(o);
        }
        return list;
    }

    // Saves today's report into the reports folder, then starts a fresh day.
    // Returns the saved file (or null if it could not be written).
    public File startNewDay() {
        File saved = null;
        File dir = new File("reports");
        if (dir.exists() || dir.mkdirs()) {
            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss"));
            File f = new File(dir, "sales_report_" + stamp + ".txt");
            try (PrintWriter pw = new PrintWriter(new FileWriter(f))) {
                pw.print(buildReport());
                saved = f;
            } catch (IOException e) {
                System.out.println("Could not save the day's report: " + e.getMessage());
            }
        }
        for (Order o : orders.getAllOrders()) closedTokens.add(o.getToken());
        dayStart = LocalDateTime.now();
        return saved;
    }

    // ---------- figures ----------

    public int getStatusCount(OrderStatus status) {
        int n = 0;
        for (Order o : getCurrentOrders()) {
            if (o.getStatus() == status) n++;
        }
        return n;
    }

    public int getTotalOrderCount() {
        return getCurrentOrders().size();
    }

    // Cancelled orders are not sales
    public int getValidOrderCount() {
        return getTotalOrderCount() - getStatusCount(OrderStatus.CANCELLED);
    }

    public double getRevenue() {
        double revenue = 0;
        for (Order o : getCurrentOrders()) {
            if (o.getStatus() != OrderStatus.CANCELLED) revenue += o.getTotal();
        }
        return revenue;
    }

    public double getAverageOrderValue() {
        int valid = getValidOrderCount();
        return valid == 0 ? 0 : getRevenue() / valid;
    }

    // item name -> quantity sold, sorted with the best seller first
    public Map<String, Integer> getItemsSold() {
        Map<String, Integer> itemsSold = new HashMap<>();
        for (Order o : getCurrentOrders()) {
            if (o.getStatus() == OrderStatus.CANCELLED) continue;
            for (OrderLine l : o.getLines()) {
                itemsSold.merge(l.getItem().getName(), l.getQuantity(), Integer::sum);
            }
        }
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(itemsSold.entrySet());
        sorted.sort((a, b) -> {
            int cmp = b.getValue().compareTo(a.getValue());
            return cmp != 0 ? cmp : a.getKey().compareTo(b.getKey());
        });
        Map<String, Integer> result = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> e : sorted) {
            result.put(e.getKey(), e.getValue());
        }
        return result;
    }

    public Map<String, Double> getCategoryRevenue() {
        Map<String, Double> categoryRevenue = new TreeMap<>();
        for (Order o : getCurrentOrders()) {
            if (o.getStatus() == OrderStatus.CANCELLED) continue;
            for (OrderLine l : o.getLines()) {
                categoryRevenue.merge(l.getItem().getCategory(), l.getSubtotal(), Double::sum);
            }
        }
        return categoryRevenue;
    }

    public String buildReport() {
        int valid = getValidOrderCount();
        double revenue = getRevenue();
        Map<String, Integer> itemsSold = getItemsSold();
        Map<String, Double> categoryRevenue = getCategoryRevenue();

        StringBuilder sb = new StringBuilder();
        sb.append("===== DAILY SALES REPORT (").append(LocalDate.now()).append(") =====\n");
        sb.append("Tracking since        : ").append(dayStart.format(DateTimeFormatter.ofPattern("HH:mm:ss"))).append("\n");
        sb.append("Total orders received : ").append(getTotalOrderCount()).append("\n");
        sb.append("  Waiting / Preparing : ").append(getStatusCount(OrderStatus.PLACED)).append(" / ")
          .append(getStatusCount(OrderStatus.PREPARING)).append("\n");
        sb.append("  Ready / Collected   : ").append(getStatusCount(OrderStatus.READY)).append(" / ")
          .append(getStatusCount(OrderStatus.COLLECTED)).append("\n");
        sb.append("  Cancelled           : ").append(getStatusCount(OrderStatus.CANCELLED)).append("\n");
        sb.append(String.format("Revenue (excl. cancelled): Rs.%.2f\n", revenue));
        if (valid > 0) {
            sb.append(String.format("Average order value   : Rs.%.2f\n", revenue / valid));
        }

        sb.append("\nItem-wise sales (highest first):\n");
        if (itemsSold.isEmpty()) {
            sb.append("  (no sales yet)\n");
        } else {
            for (Map.Entry<String, Integer> e : itemsSold.entrySet()) {
                sb.append(String.format("  %-24s %d sold\n", e.getKey(), e.getValue()));
            }
            Map.Entry<String, Integer> best = itemsSold.entrySet().iterator().next();
            sb.append("Best seller: ").append(best.getKey()).append(" (").append(best.getValue()).append(" sold)\n");
        }

        sb.append("\nRevenue by category:\n");
        if (categoryRevenue.isEmpty()) {
            sb.append("  (none)\n");
        } else {
            for (Map.Entry<String, Double> e : categoryRevenue.entrySet()) {
                sb.append(String.format("  %-12s Rs.%.2f\n", e.getKey(), e.getValue()));
            }
        }
        sb.append("=============================================\n");
        return sb.toString();
    }

    public void display() {
        System.out.println();
        System.out.print(buildReport());
    }

    public void exportToFile(String fileName) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(fileName))) {
            pw.print(buildReport());
            System.out.println("Report saved to " + fileName);
        } catch (IOException e) {
            System.out.println("Could not save report: " + e.getMessage());
        }
    }
}
