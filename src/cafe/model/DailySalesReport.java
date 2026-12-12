package cafe.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// This class makes the sales report for one day.
// It counts the orders, the total sales, the sales per hour, and the sales per item.
public class DailySalesReport {

    // this small class keeps the sales of one item
    public static class ItemSales {
        // the name of the item
        private final String name;
        // how many of this item were sold
        private int quantity;
        // how much money this item made
        private double amount;

        // make a new item sales with the name
        ItemSales(String name) {
            this.name = name;
        }

        // add more quantity and money to this item
        void add(int qty, double money) {
            this.quantity += qty;
            this.amount += money;
        }

        // get the item name
        public String getName() {
            return name;
        }

        // get how many were sold
        public int getQuantity() {
            return quantity;
        }

        // get the money made
        public double getAmount() {
            return amount;
        }
    }

    // the date of the report
    private final LocalDate date;
    // how many orders were completed
    private int orderCount;
    // the total money of all orders (after the refunds are taken out)
    private double totalSales;
    // how many refunds were given on this date
    private int refundCount;
    // the money that was refunded on this date
    private double refundTotal;
    // the money made in each hour (24 hours in a day)
    private final double[] hourlyRevenue = new double[24];
    // the list of items sold
    private final List<ItemSales> items = new ArrayList<>();

    // private so we can only make a report using the build method
    private DailySalesReport(LocalDate date) {
        this.date = date;
    }

    // make the report for one date using the list of orders
    public static DailySalesReport build(LocalDate date, List<Order> orders) {
        DailySalesReport report = new DailySalesReport(date);
        // this map groups the sales by item name
        Map<String, ItemSales> byName = new LinkedHashMap<>();

        for (Order order : orders) {
            // skip the orders that are not completed
            if (order.getStatus() != OrderStatus.COMPLETED || order.getCompletedAt() == null) {
                continue;
            }
            // skip the orders that are not from this date
            if (!order.getCompletedAt().toLocalDate().equals(date)) {
                continue;
            }
            // add this order to the totals
            report.orderCount++;
            report.totalSales += order.getTotal();
            report.hourlyRevenue[order.getCompletedAt().getHour()] += order.getTotal();
            // add each line of the order to its item
            for (OrderLine line : order.getLines()) {
                byName.computeIfAbsent(line.getItemName(), ItemSales::new)
                        .add(line.getQuantity(), line.getSubtotal());
            }
        }

        // take out the refunds that were given on this date (they can be for orders of older dates too)
        // the hourly chart keeps the sales before the refunds, so it never goes below zero
        for (Order order : orders) {
            for (Refund refund : order.getRefunds()) {
                if (!refund.getRefundedAt().toLocalDate().equals(date)) {
                    continue;
                }
                report.refundCount++;
                report.refundTotal += refund.getTotal();
                report.totalSales -= refund.getTotal();
                for (Refund.Line refunded : refund.getLines()) {
                    OrderLine original = order.findLine(refunded.getItemName());
                    double beforeTax = original == null ? 0 : original.getUnitPrice() * refunded.getQuantity();
                    byName.computeIfAbsent(refunded.getItemName(), ItemSales::new)
                            .add(-refunded.getQuantity(), -beforeTax);
                }
            }
        }

        report.items.addAll(byName.values());
        // hide the items that were sold and refunded fully on the same date
        report.items.removeIf(i -> i.quantity == 0 && Math.abs(i.amount) < 0.005);
        // sort the items: most sold first, if same then by name
        report.items.sort((a, b) -> a.quantity != b.quantity
                ? Integer.compare(b.quantity, a.quantity)
                : a.name.compareToIgnoreCase(b.name));
        return report;
    }

    // get the date of the report
    public LocalDate getDate() {
        return date;
    }

    // get how many orders were completed
    public int getOrderCount() {
        return orderCount;
    }

    // get the total sales
    public double getTotalSales() {
        return totalSales;
    }

    // get how many refunds were given
    public int getRefundCount() {
        return refundCount;
    }

    // get the money that was refunded
    public double getRefundTotal() {
        return refundTotal;
    }

    // get the money made per hour (before the refunds)
    public double[] getHourlyRevenue() {
        return hourlyRevenue;
    }

    // get the list of items sold
    public List<ItemSales> getItems() {
        return items;
    }
}