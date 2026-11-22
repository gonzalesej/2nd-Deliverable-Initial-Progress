package cafe.model;

// This enum lists the statuses of an order.
// Each status has a label that we show on the screen.
public enum OrderStatus {
    WAITING("Waiting"),
    PREPARING("Preparing"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    // the text we show for the status
    private final String label;

    // save the label when the status is made
    OrderStatus(String label) {
        this.label = label;
    }

    // get the label text
    public String getLabel() {
        return label;
    }

    // show the label when we print the status
    @Override
    public String toString() {
        return label;
    }
}