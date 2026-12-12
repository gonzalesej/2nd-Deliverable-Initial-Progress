package cafe.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// This class makes the sales report for a range of dates (from one date to another date).
// Both dates are included. It counts the orders, the total sales, the sales per day,
// the sales per item, and keeps the list of completed orders.
public class SalesRangeReport {

    // this small class keeps the sales of one day
    public static class DaySales {
        // the day
        private final LocalDate date;
        // how many orders were completed on this day
        private int orderCount;
        // the money made on this day (before the refunds)
        private double amount;
        // the money that was refunded on this day
        private double refunded;

        // make the sales of a day
        DaySales(LocalDate date) {
            this.date = date;
        }

        // get the day
        public LocalDate getDate() {
            return date;
        }

        // get how many orders
        public int getOrderCount() {
            return orderCount;
        }

        // get the money made (before the refunds)
        public double getAmount() {
            return amount;
        }

        // get the money that was refunded on this day
        public double getRefunded() {
            return refunded;
        }

        // get the money made after the refunds
        public double getNet() {
            return amount - refunded;
        }
    }

    // the first and last date of the report
    private final LocalDate from;
    private final LocalDate to;
    // how many orders were completed in the range
    private int orderCount;
    // the total money in the range (after the refunds are taken out)
    private double totalSales;
    // how many refunds were given in the range
    private int refundCount;
    // the money that was refunded in the range
    private double refundTotal;
    // the sales of each day (every day in the range is here, even with no sales)
    private final List<DaySales> days = new ArrayList<>();
    // the list of items sold (best sellers first)
    private final List<DailySalesReport.ItemSales> items = new ArrayList<>();
    // the completed orders in the range (oldest first)
    private final List<Order> orders = new ArrayList<>();

    // private so we can only make a report using the build method
    private SalesRangeReport(LocalDate from, LocalDate to) {
        this.from = from;
        this.to = to;
    }

    // make the report from one date to another date using the list of orders
    // if "from" is after "to", we swap them
    public static SalesRangeReport build(LocalDate from, LocalDate to, List<Order> allOrders) {
        if (from.isAfter(to)) {
            LocalDate temp = from;
            from = to;
            to = temp;
        }
        SalesRangeReport report = new SalesRangeReport(from, to);

        // make one row for each day in the range
        Map<LocalDate, DaySales> byDay = new LinkedHashMap<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            DaySales day = new DaySales(d);
            byDay.put(d, day);
            report.days.add(day);
        }

        // this map groups the sales by item name
        Map<String, DailySalesReport.ItemSales> byName = new LinkedHashMap<>();
        for (Order order : allOrders) {
            // skip the orders that are not completed
            if (order.getStatus() != OrderStatus.COMPLETED || order.getCompletedAt() == null) {
                continue;
            }
            // skip the orders that are outside the range
            DaySales day = byDay.get(order.getCompletedAt().toLocalDate());
            if (day == null) {
                continue;
            }
            // add this order to the totals
            report.orders.add(order);
            report.orderCount++;
            report.totalSales += order.getTotal();
            day.orderCount++;
            day.amount += order.getTotal();
            // add each line of the order to its item
            for (OrderLine line : order.getLines()) {
                byName.computeIfAbsent(line.getItemName(), DailySalesReport.ItemSales::new)
                        .add(line.getQuantity(), line.getSubtotal());
            }
        }

        // take out the refunds that were given in the range (they can be for orders of older dates too)
        for (Order order : allOrders) {
            for (Refund refund : order.getRefunds()) {
                DaySales day = byDay.get(refund.getRefundedAt().toLocalDate());
                if (day == null) {
                    continue;
                }
                report.refundCount++;
                report.refundTotal += refund.getTotal();
                report.totalSales -= refund.getTotal();
                day.refunded += refund.getTotal();
                for (Refund.Line refunded : refund.getLines()) {
                    OrderLine original = order.findLine(refunded.getItemName());
                    double beforeTax = original == null ? 0 : original.getUnitPrice() * refunded.getQuantity();
                    byName.computeIfAbsent(refunded.getItemName(), DailySalesReport.ItemSales::new)
                            .add(-refunded.getQuantity(), -beforeTax);
                }
            }
        }

        report.items.addAll(byName.values());
        // hide the items that were sold and refunded fully in the same range
        report.items.removeIf(i -> i.getQuantity() == 0 && Math.abs(i.getAmount()) < 0.005);
        // sort the items: most sold first, if same then by name
        report.items.sort((a, b) -> a.getQuantity() != b.getQuantity()
                ? Integer.compare(b.getQuantity(), a.getQuantity())
                : a.getName().compareToIgnoreCase(b.getName()));
        report.orders.sort((a, b) -> a.getCompletedAt().compareTo(b.getCompletedAt()));
        return report;
    }

    // get the first date
    public LocalDate getFrom() {
        return from;
    }

    // get the last date
    public LocalDate getTo() {
        return to;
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

    // get the average money per order (0 if there is no order)
    public double getAverageOrder() {
        return orderCount == 0 ? 0 : totalSales / orderCount;
    }

    // get the sales of each day
    public List<DaySales> getDays() {
        return days;
    }

    // get the list of items sold
    public List<DailySalesReport.ItemSales> getItems() {
        return items;
    }

    // get the completed orders in the range
    public List<Order> getOrders() {
        return orders;
    }
}
