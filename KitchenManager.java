import java.util.List;

public class KitchenManager {
    private final OrderManager orders;

    public KitchenManager(OrderManager orders) {
        this.orders = orders;
    }

    // Starts the oldest order that is still waiting
    public Order startNext() throws InvalidOrderException {
        for (Order o : orders.getQueueSnapshot()) {
            if (o.getStatus() == OrderStatus.PLACED) {
                o.setStatus(OrderStatus.PREPARING);
                return o;
            }
        }
        throw new InvalidOrderException("No waiting orders in the queue.");
    }

    public void markReady(int token) throws InvalidOrderException {
        Order o = findOrder(token);
        if (o.getStatus() != OrderStatus.PREPARING) {
            throw new InvalidOrderException("Order " + token + " is not being prepared (status: "
                    + o.getStatus().getLabel() + ").");
        }
        o.setStatus(OrderStatus.READY);
        orders.removeFromQueue(o);
    }

    public void markCollected(int token) throws InvalidOrderException {
        Order o = findOrder(token);
        if (o.getStatus() != OrderStatus.READY) {
            throw new InvalidOrderException("Order " + token + " is not ready for pickup (status: "
                    + o.getStatus().getLabel() + ").");
        }
        o.setStatus(OrderStatus.COLLECTED);
    }

    private Order findOrder(int token) throws InvalidOrderException {
        Order o = orders.getOrder(token);
        if (o == null) {
            throw new InvalidOrderException("No order found with token " + token + ".");
        }
        return o;
    }

    public void displayKitchenBoard() {
        System.out.println("\n=========== KITCHEN BOARD ===========");
        List<Order> queue = orders.getQueueSnapshot();
        System.out.println("In queue: " + queue.size());
        int pos = 1;
        for (Order o : queue) {
            System.out.printf("%d. Token %d | %-8s | %-9s | %s | ~%d min%n",
                    pos++, o.getToken(), o.getCustomerName(), o.getStatus(), o.itemSummary(), o.getPrepMinutes());
        }
        System.out.println("\nReady for pickup:");
        boolean any = false;
        for (Order o : orders.getAllOrders()) {
            if (o.getStatus() == OrderStatus.READY) {
                System.out.println("  Token " + o.getToken() + " | " + o.getCustomerName() + " | " + o.itemSummary());
                any = true;
            }
        }
        if (!any) System.out.println("  (none)");
        System.out.println("=====================================");
    }
}
