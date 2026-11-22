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
    // the total money of all orders
    private double totalSales;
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

        report.items.addAll(byName.values());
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

    // get the money made per hour
    public double[] getHourlyRevenue() {
        return hourlyRevenue;
    }

    // get the list of items sold
    public List<ItemSales> getItems() {
        return items;
    }
}