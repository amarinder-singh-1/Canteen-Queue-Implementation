public enum OrderStatus {
    PLACED("Placed - waiting in queue"),
    PREPARING("Being prepared by kitchen"),
    READY("Ready for pickup"),
    COLLECTED("Collected"),
    CANCELLED("Cancelled");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
