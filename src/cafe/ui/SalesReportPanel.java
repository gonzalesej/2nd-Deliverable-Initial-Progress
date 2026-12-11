package cafe.ui;

import cafe.model.DailySalesReport;
import cafe.model.Order;
import cafe.model.SalesRangeReport;
import cafe.service.CafeService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

// This class is the Sales Report tab for the manager.
// The manager chooses a "From" date and a "To" date with the calendar,
// and the screen shows all the sales between those two dates.
class SalesReportPanel extends JPanel implements Refreshable {
    // the format for the day column in the table (example: Dec 02, 2026 (Wed))
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MMM dd, yyyy (EEE)");

    // the service we use to get the data
    private final CafeService service;
    // the two calendars: the first day and the last day
    private final DatePickerField fromPicker;
    private final DatePickerField toPicker;
    // the labels for the numbers on top
    private final JLabel revenueLabel = new JLabel("-");
    private final JLabel ordersLabel = new JLabel("-");
    private final JLabel averageLabel = new JLabel("-");
    // the label that tells which dates are shown
    private final JLabel rangeLabel = new JLabel(" ");
    // the table of sales for each day
    private final DefaultTableModel daysModel = Theme.readOnlyModel("Date", "Orders", "Sales");
    // the table of the completed orders (10 rows per page)
    private final PagedTable ordersTable = new PagedTable(10, "ID", "Completed", "Customer", "Items", "Amount");
    // the table of the items sold
    private final DefaultTableModel itemsModel = Theme.readOnlyModel("Item", "Qty Sold", "Subtotal");

    // make the whole sales report screen
    SalesReportPanel(CafeService service) {
        super(new BorderLayout(10, 12));
        this.service = service;
        setBorder(Theme.pad(12));

        // the default range is the last 7 days (today included)
        fromPicker = new DatePickerField(LocalDate.now().minusDays(6));
        toPicker = new DatePickerField(LocalDate.now());

        // the buttons
        JButton show = new JButton("Show Sales");
        show.addActionListener(e -> showReport());
        JButton today = new JButton("Today");
        today.addActionListener(e -> setRange(LocalDate.now(), LocalDate.now()));
        JButton week = new JButton("Last 7 Days");
        week.addActionListener(e -> setRange(LocalDate.now().minusDays(6), LocalDate.now()));
        JButton month = new JButton("This Month");
        month.addActionListener(e -> setRange(LocalDate.now().withDayOfMonth(1), LocalDate.now()));

        // the row with the title, the calendars, and the buttons
        JPanel dateRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        dateRow.add(Theme.sectionTitle("SALES REPORT"));
        dateRow.add(Box.createHorizontalStrut(20));
        dateRow.add(new JLabel("From:"));
        dateRow.add(fromPicker);
        dateRow.add(new JLabel("To:"));
        dateRow.add(toPicker);
        dateRow.add(show);
        dateRow.add(Box.createHorizontalStrut(10));
        dateRow.add(today);
        dateRow.add(week);
        dateRow.add(month);

        // the three number cards
        JPanel cards = new JPanel(new GridLayout(1, 3, 12, 0));
        cards.add(Theme.statCard("Total Sales", revenueLabel));
        cards.add(Theme.statCard("Orders Completed", ordersLabel));
        cards.add(Theme.statCard("Average per Order", averageLabel));

        // the text that shows the dates, under the date row
        rangeLabel.setForeground(Color.GRAY);
        JPanel dateBox = new JPanel(new BorderLayout(0, 4));
        dateBox.add(dateRow, BorderLayout.NORTH);
        dateBox.add(rangeLabel, BorderLayout.SOUTH);

        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.add(dateBox, BorderLayout.NORTH);
        top.add(cards, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        // left side: tabs with the sales per day and the list of orders
        JTable daysTable = Theme.createTable(daysModel);
        Theme.setColumnWidths(daysTable, 200, 80, 120);
        Theme.setColumnWidths(ordersTable.getTable(), 60, 150, 110, 260, 90);
        JTabbedPane left = new JTabbedPane();
        left.addTab("Sales per Day", new JScrollPane(daysTable));
        left.addTab("Completed Orders", ordersTable);
        JPanel leftBox = new JPanel(new BorderLayout());
        leftBox.setBorder(Theme.titled("Sales in the Chosen Dates"));
        leftBox.add(left, BorderLayout.CENTER);

        // right side: the items sold
        JTable itemsTable = Theme.createTable(itemsModel);
        Theme.setColumnWidths(itemsTable, 170, 70, 100);
        JPanel itemsBox = new JPanel(new BorderLayout());
        itemsBox.setBorder(Theme.titled("Items Sold (best sellers first)"));
        itemsBox.setPreferredSize(new Dimension(380, 0));
        itemsBox.add(new JScrollPane(itemsTable), BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(10, 0));
        center.add(leftBox, BorderLayout.CENTER);
        center.add(itemsBox, BorderLayout.EAST);
        add(center, BorderLayout.CENTER);

        showReport();
    }

    // reload the report with the dates that are in the calendars (when the tab is opened)
    @Override
    public void refresh() {
        showReport();
    }

    // change both calendars and show the report
    private void setRange(LocalDate from, LocalDate to) {
        fromPicker.setDate(from);
        toPicker.setDate(to);
        showReport();
    }

    // read the two dates and show the report
    private void showReport() {
        LocalDate from = fromPicker.getDate();
        LocalDate to = toPicker.getDate();
        // if the manager chose the dates in the wrong order, we fix it and tell him
        if (from.isAfter(to)) {
            fromPicker.setDate(to);
            toPicker.setDate(from);
            LocalDate temp = from;
            from = to;
            to = temp;
        }
        SalesRangeReport report = service.generateRangeReport(from, to);

        // update the numbers
        revenueLabel.setText(Theme.peso(report.getTotalSales()));
        ordersLabel.setText(String.valueOf(report.getOrderCount()));
        averageLabel.setText(Theme.peso(report.getAverageOrder()));
        rangeLabel.setText("Showing completed orders from " + from.format(DAY) + " to " + to.format(DAY)
                + " (" + report.getDays().size() + " day(s)).");

        // the sales per day (newest day first)
        daysModel.setRowCount(0);
        List<SalesRangeReport.DaySales> days = report.getDays();
        for (int i = days.size() - 1; i >= 0; i--) {
            SalesRangeReport.DaySales d = days.get(i);
            daysModel.addRow(new Object[]{d.getDate().format(DAY), d.getOrderCount(), Theme.peso(d.getAmount())});
        }

        // the completed orders (newest first)
        List<Object[]> rows = new ArrayList<>();
        List<Order> orders = report.getOrders();
        for (int i = orders.size() - 1; i >= 0; i--) {
            Order o = orders.get(i);
            rows.add(new Object[]{"#" + o.getId(), o.getCompletedAt().format(Theme.DATE_TIME), o.getCustomerName(),
                    o.getItemsSummary(), Theme.peso(o.getTotal())});
        }
        ordersTable.setRows(rows);

        // the items sold
        itemsModel.setRowCount(0);
        for (DailySalesReport.ItemSales item : report.getItems()) {
            itemsModel.addRow(new Object[]{item.getName(), item.getQuantity(), Theme.peso(item.getAmount())});
        }
    }
}
