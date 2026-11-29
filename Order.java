import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class Order {
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final int token;
    private final String customerName;
    private final List<OrderLine> lines;
    private final double total;
    private final int prepMinutes;
    private final LocalDateTime placedAt;
    private OrderStatus status;

    public Order(int token, String customerName, List<OrderLine> lines) {
        this.token = token;
        this.customerName = (customerName == null || customerName.trim().isEmpty()) ? "Guest" : customerName.trim();
        this.lines = new ArrayList<>(lines);
        this.placedAt = LocalDateTime.now();
        this.status = OrderStatus.PLACED;

        double sum = 0;
        int maxPrep = 0;
        for (OrderLine line : lines) {
            sum += line.getSubtotal();
            // items are cooked in parallel, so the longest item decides the prep time
            maxPrep = Math.max(maxPrep, line.getItem().getPrepMinutes());
        }
        this.total = sum;
        this.prepMinutes = maxPrep;
    }

    public int getToken() { return token; }
    public String getCustomerName() { return customerName; }
    public List<OrderLine> getLines() { return lines; }
    public double getTotal() { return total; }
    public int getPrepMinutes() { return prepMinutes; }
    public LocalDateTime getPlacedAt() { return placedAt; }
    public OrderStatus getStatus() { return status; }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public String itemSummary() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            OrderLine l = lines.get(i);
            if (i > 0) sb.append(", ");
            sb.append(l.getQuantity()).append(" x ").append(l.getItem().getName());
        }
        return sb.toString();
    }

    // Plain-text receipt, used by both the console and the GUI
    public String detailsText() {
        StringBuilder sb = new StringBuilder();
        sb.append("------------------------------------------\n");
        sb.append("Token No   : ").append(token).append("\n");
        sb.append("Customer   : ").append(customerName).append("\n");
        sb.append("Placed at  : ").append(placedAt.format(TIME_FMT)).append("\n");
        sb.append("Status     : ").append(status.getLabel()).append("\n");
        for (OrderLine l : lines) {
            sb.append(String.format("  %-22s x%-3d Rs.%7.2f\n",
                    l.getItem().getName(), l.getQuantity(), l.getSubtotal()));
        }
        sb.append(String.format("Total      : Rs.%.2f\n", total));
        sb.append("------------------------------------------\n");
        return sb.toString();
    }

    public void printDetails() {
        System.out.print(detailsText());
    }
}
