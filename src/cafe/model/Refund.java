package cafe.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// This class is one refund that was given to a customer for an order that was already paid.
// A refund can have many lines (one for each item that was returned).
// It remembers the staff who asked for it and the manager who approved it with the manager code.
public class Refund {

    // this small class is one item that was refunded
    public static class Line {
        // the name of the item
        private final String itemName;
        // how many of this item were refunded
        private final int quantity;
        // the money given back for this item (the tax is included)
        private final double amount;

        // make a refund line
        public Line(String itemName, int quantity, double amount) {
            this.itemName = itemName;
            this.quantity = quantity;
            this.amount = amount;
        }

        // get the item name
        public String getItemName() {
            return itemName;
        }

        // get how many were refunded
        public int getQuantity() {
            return quantity;
        }

        // get the money given back
        public double getAmount() {
            return amount;
        }
    }

    // the id of the refund
    private final int id;
    // the id of the order that is refunded
    private final int orderId;
    // when the order was made (we use it together with the id to find the right order)
    private final LocalDateTime orderCreatedAt;
    // the items that were refunded
    private final List<Line> lines;
    // why the customer wants the refund
    private final String reason;
    // the staff who asked for the refund
    private final String requestedBy;
    // the manager who approved it with the manager code
    private final String approvedBy;
    // when the refund was done
    private final LocalDateTime refundedAt;

    // make a refund with all the info
    public Refund(int id, int orderId, LocalDateTime orderCreatedAt, List<Line> lines, String reason,
                  String requestedBy, String approvedBy, LocalDateTime refundedAt) {
        this.id = id;
        this.orderId = orderId;
        this.orderCreatedAt = orderCreatedAt;
        this.lines = new ArrayList<>(lines);
        this.reason = reason;
        this.requestedBy = requestedBy;
        this.approvedBy = approvedBy;
        this.refundedAt = refundedAt;
    }

    // get the refund id
    public int getId() {
        return id;
    }

    // get the order id
    public int getOrderId() {
        return orderId;
    }

    // get the time the order was made
    public LocalDateTime getOrderCreatedAt() {
        return orderCreatedAt;
    }

    // get the refunded items
    public List<Line> getLines() {
        return lines;
    }

    // get the reason
    public String getReason() {
        return reason;
    }

    // get the staff who asked for the refund
    public String getRequestedBy() {
        return requestedBy;
    }

    // get the manager who approved the refund
    public String getApprovedBy() {
        return approvedBy;
    }

    // get the time of the refund
    public LocalDateTime getRefundedAt() {
        return refundedAt;
    }

    // add up all the lines to get the money given back
    public double getTotal() {
        double total = 0;
        for (Line line : lines) {
            total += line.amount;
        }
        return total;
    }

    // make a short text of the refunded items, example: "1x Latte, 2x Mocha"
    public String getItemsSummary() {
        StringBuilder sb = new StringBuilder();
        for (Line line : lines) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(line.quantity).append("x ").append(line.itemName);
        }
        return sb.toString();
    }
}
