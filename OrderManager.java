import java.util.*;

public class OrderManager {
    private final MenuManager menu;
    private final Map<Integer, Order> allOrders = new LinkedHashMap<>();
    private final Queue<Order> kitchenQueue = new LinkedList<>(); // PLACED and PREPARING orders, FIFO
    private int nextToken = 101;

    public OrderManager(MenuManager menu) {
        this.menu = menu;
    }

    // cart: item id -> quantity
    public Order placeOrder(String customerName, Map<Integer, Integer> cart) throws InvalidOrderException {
        if (cart == null || cart.isEmpty()) {
            throw new InvalidOrderException("Your cart is empty.");
        }

        // First validate everything, so stock is only touched if the whole order is valid
        List<OrderLine> lines = new ArrayList<>();
        for (Map.Entry<Integer, Integer> e : cart.entrySet()) {
            MenuItem item = menu.getItem(e.getKey());
            int qty = e.getValue();
            if (item == null) {
                throw new InvalidOrderException("Item ID " + e.getKey() + " does not exist.");
            }
            if (qty <= 0) {
                throw new InvalidOrderException("Quantity must be at least 1 for " + item.getName() + ".");
            }
            if (item.getStock() < qty) {
                throw new InvalidOrderException("Only " + item.getStock() + " of " + item.getName() + " left.");
            }
            lines.add(new OrderLine(item, qty));
        }

        for (OrderLine line : lines) {
            line.getItem().reduceStock(line.getQuantity());
        }

        Order order = new Order(nextToken++, customerName, lines);
        allOrders.put(order.getToken(), order);
        kitchenQueue.add(order);
        return order;
    }

    // A student can cancel only while the kitchen has not started the order
    public void cancelOrder(int token) throws InvalidOrderException {
        Order order = allOrders.get(token);
        if (order == null) {
            throw new InvalidOrderException("No order found with token " + token + ".");
        }
        if (order.getStatus() != OrderStatus.PLACED) {
            throw new InvalidOrderException("Order " + token + " cannot be cancelled (status: "
                    + order.getStatus().getLabel() + ").");
        }
        kitchenQueue.remove(order);
        for (OrderLine line : order.getLines()) {
            line.getItem().restoreStock(line.getQuantity());
        }
        order.setStatus(OrderStatus.CANCELLED);
    }

    public Order getOrder(int token) {
        return allOrders.get(token);
    }

    public Collection<Order> getAllOrders() {
        return allOrders.values();
    }

    public List<Order> getQueueSnapshot() {
        return new ArrayList<>(kitchenQueue);
    }

    public void removeFromQueue(Order order) {
        kitchenQueue.remove(order);
    }

    // Position in line (1 = next/being prepared). Returns 0 if the order is not in the queue.
    public int getQueuePosition(Order order) {
        int pos = 1;
        for (Order o : kitchenQueue) {
            if (o == order) return pos;
            pos++;
        }
        return 0;
    }

    // Estimated minutes until ready = prep time of all orders ahead + this order's own prep time
    public int getEstimatedWaitMinutes(Order order) {
        int total = 0;
        for (Order o : kitchenQueue) {
            total += o.getPrepMinutes();
            if (o == order) return total;
        }
        return 0;
    }
}
