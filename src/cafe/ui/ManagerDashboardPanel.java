package cafe.ui;

import cafe.model.DailySalesReport;
import cafe.service.CafeService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

// This class is the Dashboard tab for the manager.
// It shows the daily summary numbers, the sales per hour chart, and the items sold for one day.
class ManagerDashboardPanel extends JPanel implements Refreshable {
    // the service we use to get the data
    private final CafeService service;
    // the box where the manager types the date of the report
    private final JTextField dateField = new JTextField(LocalDate.now().toString(), 10);
    // the labels for the three numbers
    private final JLabel revenueLabel = new JLabel("-");
    private final JLabel queueLabel = new JLabel("-");
    private final JLabel completedLabel = new JLabel("-");
    private final JLabel refundsLabel = new JLabel("-");
    // the chart of the sales per hour
    private final SalesTrendChart chart = new SalesTrendChart();
    // the table model for the items sold
    private final DefaultTableModel itemsModel = Theme.readOnlyModel("Item", "Qty Sold", "Subtotal");

    // make the whole dashboard screen
    ManagerDashboardPanel(CafeService service) {
        super(new BorderLayout(10, 12));
        this.service = service;
        setBorder(Theme.pad(12));

        // date selector (daily sales report) + metric cards
        JButton show = new JButton("Show");
        JButton today = new JButton("Today");
        show.addActionListener(e -> showTypedDate());
        // the Today button puts today's date and shows the report
        today.addActionListener(e -> {
            dateField.setText(LocalDate.now().toString());
            showTypedDate();
        });
        // pressing Enter in the date box also shows the report
        dateField.addActionListener(e -> showTypedDate());
        JPanel dateRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        dateRow.add(Theme.sectionTitle("DAILY SUMMARY METRICS"));
        dateRow.add(Box.createHorizontalStrut(20));
        dateRow.add(new JLabel("Report date (yyyy-MM-dd):"));
        dateRow.add(dateField);
        dateRow.add(show);
        dateRow.add(today);

        // the three number cards
        JPanel cards = new JPanel(new GridLayout(1, 4, 12, 0));
        cards.add(Theme.statCard("Total Revenue (after refunds)", revenueLabel));
        cards.add(Theme.statCard("Active Queue Count (now)", queueLabel));
        cards.add(Theme.statCard("Orders Completed", completedLabel));
        cards.add(Theme.statCard("Refunds", refundsLabel));

        // top part: the date row and the cards
        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.add(dateRow, BorderLayout.NORTH);
        top.add(cards, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        // sales trend (left) and items sold (right)
        JPanel chartBox = new JPanel(new BorderLayout());
        chartBox.setBorder(Theme.titled("Daily Sales Trend (sales per hour, before refunds)"));
        chartBox.add(chart, BorderLayout.CENTER);

        JTable itemsTable = Theme.createTable(itemsModel);
        Theme.setColumnWidths(itemsTable, 170, 70, 100);
        JPanel itemsBox = new JPanel(new BorderLayout());
        itemsBox.setBorder(Theme.titled("Items Sold (best sellers first)"));
        itemsBox.setPreferredSize(new Dimension(380, 0));
        itemsBox.add(new JScrollPane(itemsTable), BorderLayout.CENTER);

        // put the chart and the items table side by side
        JPanel center = new JPanel(new BorderLayout(10, 0));
        center.add(chartBox, BorderLayout.CENTER);
        center.add(itemsBox, BorderLayout.EAST);
        add(center, BorderLayout.CENTER);

        refresh();
    }

    // reload the report using the date in the box
    // if the date is not valid, we use today
    @Override
    public void refresh() {
        LocalDate date;
        try {
            date = LocalDate.parse(dateField.getText().trim());
        } catch (DateTimeParseException e) {
            date = LocalDate.now();
            dateField.setText(date.toString());
        }
        showReport(date);
    }

    // show the report of the date typed by the user
    // if the date is wrong, show an error message
    private void showTypedDate() {
        try {
            showReport(LocalDate.parse(dateField.getText().trim()));
        } catch (DateTimeParseException e) {
            Theme.error(this, "Enter the date as yyyy-MM-dd, for example " + LocalDate.now() + ".");
        }
    }

    // make the report of one date and show it on the screen
    private void showReport(LocalDate date) {
        DailySalesReport report = service.generateDailyReport(date);
        // update the three numbers and the chart
        revenueLabel.setText(Theme.peso(report.getTotalSales()));
        completedLabel.setText(String.valueOf(report.getOrderCount()));
        refundsLabel.setText(report.getRefundCount() == 0 ? Theme.peso(0)
                : Theme.peso(report.getRefundTotal()) + " (" + report.getRefundCount() + ")");
        queueLabel.setText(String.valueOf(service.getActiveQueueCount()));
        chart.setData(report.getHourlyRevenue());

        // update the table of items sold
        itemsModel.setRowCount(0);
        for (DailySalesReport.ItemSales item : report.getItems()) {
            itemsModel.addRow(new Object[]{item.getName(), item.getQuantity(), Theme.peso(item.getAmount())});
        }
    }
}