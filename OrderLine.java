public class OrderLine {
    private final MenuItem item;
    private final int quantity;
    private final double unitPrice; // price at the time of ordering

    public OrderLine(MenuItem item, int quantity) {
        this.item = item;
        this.quantity = quantity;
        this.unitPrice = item.getPrice();
    }

    public MenuItem getItem() { return item; }
    public int getQuantity() { return quantity; }
    public double getUnitPrice() { return unitPrice; }

    public double getSubtotal() {
        return unitPrice * quantity;
    }
}
