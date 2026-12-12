package cafe.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// This class is one order from a customer.
// It has the customer, the staff, the items, the status, and the times.
public class Order {
    // the id of the order
    private final int id;
    // the name of the customer
    private final String customerName;
    // the name of the staff who took the order
    private final String staffName;
    // the tax rate in percent
    private final double taxRate;
    // the items inside the order
    private final List<OrderLine> lines;
    // when the order was made
    private final LocalDateTime createdAt;
    // the status of the order (like waiting or completed)
    private OrderStatus status;
    // when the order was completed (null if not yet)
    private LocalDateTime completedAt;
    // the refunds that were given for this order (empty if there is none)
    private final List<Refund> refunds = new ArrayList<>();

    // make a new order, it starts as waiting and the time is now
    public Order(int id, String customerName, String staffName, double taxRate, List<OrderLine> lines) {
        this(id, customerName, staffName, taxRate, lines, LocalDateTime.now(), OrderStatus.WAITING, null);
    }

    // make an order with all the info (we use this when we load old orders)
    public Order(int id, String customerName, String staffName, double taxRate, List<OrderLine> lines,
                 LocalDateTime createdAt, OrderStatus status, LocalDateTime completedAt) {
        this.id = id;
        this.customerName = customerName;
        this.staffName = staffName;
        this.taxRate = taxRate;
        this.lines = lines;
        this.createdAt = createdAt;
        this.status = status;
        this.completedAt = completedAt;
    }

    // get the id
    public int getId() {
        return id;
    }

    // get the customer name
    public String getCustomerName() {
        return customerName;
    }

    // get the staff name
    public String getStaffName() {
        return staffName;
    }

    // get the tax rate
    public double getTaxRate() {
        return taxRate;
    }

    // get the items in the order
    public List<OrderLine> getLines() {
        return lines;
    }

    // get the time the order was made
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    // get the status
    public OrderStatus getStatus() {
        return status;
    }

    // change the status
    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    // get the time the order was completed
    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    // change the time the order was completed
    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    // add up all the lines to get the subtotal (before tax)
    public double getSubtotal() {
        double total = 0;
        for (OrderLine line : lines) {
            total += line.getSubtotal();
        }
        return total;
    }

    // get the tax money (subtotal times the tax rate)
    public double getTaxAmount() {
        return Math.round(getSubtotal() * taxRate) / 100.0;
    }

    // get the final total (subtotal plus tax)
    public double getTotal() {
        return getSubtotal() + getTaxAmount();
    }

    // make a short text of the items
    // example: "2x Cappuccino, 1x Butter Croissant"
    public String getItemsSummary() {
        StringBuilder sb = new StringBuilder();
        for (OrderLine line : lines) {
            // put a comma between the items
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(line.getQuantity()).append("x ").append(line.getItemName());
        }
        return sb.toString();
    }

    // ---- refunds ----

    // get the refunds of this order
    public List<Refund> getRefunds() {
        return refunds;
    }

    // add a refund to this order
    public void addRefund(Refund refund) {
        refunds.add(refund);
    }

    // add up all the money that was refunded for this order
    public double getRefundedAmount() {
        double total = 0;
        for (Refund refund : refunds) {
            total += refund.getTotal();
        }
        return total;
    }

    // the money we kept after the refunds (the total minus the refunded money)
    public double getNetTotal() {
        return getTotal() - getRefundedAmount();
    }

    // how many of this item were already refunded
    public int getRefundedQuantity(String itemName) {
        int qty = 0;
        for (Refund refund : refunds) {
            for (Refund.Line line : refund.getLines()) {
                if (line.getItemName().equals(itemName)) {
                    qty += line.getQuantity();
                }
            }
        }
        return qty;
    }

    // how many of this item can still be refunded
    public int getRefundableQuantity(OrderLine line) {
        return line.getQuantity() - getRefundedQuantity(line.getItemName());
    }

    // only completed orders can be refunded, and only if something is left to refund
    public boolean canBeRefunded() {
        if (status != OrderStatus.COMPLETED) {
            return false;
        }
        for (OrderLine line : lines) {
            if (getRefundableQuantity(line) > 0) {
                return true;
            }
        }
        return false;
    }

    // true if every item of the order was refunded
    public boolean isFullyRefunded() {
        return !refunds.isEmpty() && !canBeRefunded();
    }

    // find the line of an item by name (null if not found)
    public OrderLine findLine(String itemName) {
        for (OrderLine line : lines) {
            if (line.getItemName().equals(itemName)) {
                return line;
            }
        }
        return null;
    }

    // the text we show as the status in the lists
    // it says "Refunded" or "Partial Refund" when the order has refunds
    public String getStatusLabel() {
        if (refunds.isEmpty()) {
            return status.getLabel();
        }
        return isFullyRefunded() ? "Refunded" : "Partial Refund";
    }
}
