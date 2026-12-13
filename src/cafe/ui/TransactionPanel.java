package cafe.ui;

import cafe.model.Order;
import cafe.model.OrderStatus;
import cafe.model.Refund;
import cafe.service.CafeService;

import javax.swing.*;
import java.awt.*;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// This class is the Transactions tab for the manager.
// It shows every order that was recorded, with a search box, a date range calendar, and pages.
// The "Process Time" column shows how long the order took (from the time it was made until it was completed).
class TransactionPanel extends JPanel implements Refreshable {
    // the service we use to get the orders
    private final CafeService service;
    // the box where the manager types the search text
    private final JTextField searchField = new JTextField(30);
    // the check box that turns the date filter on or off
    private final JCheckBox useDates = new JCheckBox("Filter by date");
    // the two calendars: the first day and the last day
    private final DatePickerField fromPicker = new DatePickerField(LocalDate.now().minusDays(6));
    private final DatePickerField toPicker = new DatePickerField(LocalDate.now());
    // the label that shows how many transactions were found
    private final JLabel countLabel = new JLabel(" ");
    // the table that shows 12 rows per page
    private final PagedTable paged = new PagedTable(12, "ID", "Date/Time", "Customer", "Items", "Amount",
            "Refunded", "Process Time", "Status");

    // make the whole transactions screen
    TransactionPanel(CafeService service) {
        super(new BorderLayout(10, 10));
        this.service = service;
        setBorder(Theme.pad(12));

        // first row: the title, the search box, and the count
        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchRow.add(Theme.sectionTitle("TRANSACTION HISTORY"));
        searchRow.add(Box.createHorizontalStrut(20));
        searchRow.add(new JLabel("Search:"));
        searchRow.add(searchField);
        searchRow.add(countLabel);

        // second row: the date filter with the two calendars and quick buttons
        JButton today = new JButton("Today");
        today.addActionListener(e -> setRange("Today", LocalDate.now(), LocalDate.now()));
        JButton week = new JButton("Last 7 Days");
        week.addActionListener(e -> setRange("Last 7 Days", LocalDate.now().minusDays(6), LocalDate.now()));
        JButton month = new JButton("This Month");
        month.addActionListener(e -> setRange("This Month", LocalDate.now().withDayOfMonth(1), LocalDate.now()));
        JPanel dateRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        dateRow.add(useDates);
        dateRow.add(new JLabel("From:"));
        dateRow.add(fromPicker);
        dateRow.add(new JLabel("To:"));
        dateRow.add(toPicker);
        dateRow.add(today);
        dateRow.add(week);
        dateRow.add(month);

        JPanel top = new JPanel(new GridLayout(2, 1, 0, 6));
        top.add(searchRow);
        top.add(dateRow);
        add(top, BorderLayout.NORTH);

        // the table in the middle
        Theme.setColumnWidths(paged.getTable(), 60, 160, 120, 300, 90, 90, 100, 100);
        add(paged, BorderLayout.CENTER);

        // search again every time the text, the check box, or a date changes
        Theme.onChange(searchField, () -> timedRefresh("Search"));
        useDates.addActionListener(e -> timedRefresh(useDates.isSelected() ? "Filter by date" : "Show all"));
        fromPicker.onChange(() -> timedRefresh("Filter by date"));
        toPicker.onChange(() -> timedRefresh("Filter by date"));
        refresh();
    }

    // change both calendars, turn the date filter on, and show the orders
    private void setRange(String action, LocalDate from, LocalDate to) {
        useDates.setSelected(true);
        // we change the dates without the listener running twice
        fromPicker.onChange(null);
        toPicker.onChange(null);
        fromPicker.setDate(from);
        toPicker.setDate(to);
        fromPicker.onChange(() -> timedRefresh("Filter by date"));
        toPicker.onChange(() -> timedRefresh("Filter by date"));
        timedRefresh(action);
    }

    // reload the orders and show how long it took
    private void timedRefresh(String action) {
        // read the typed dates first, so an error message is not counted in the time
        if (useDates.isSelected()) {
            fromPicker.getDate();
            toPicker.getDate();
        }
        long start = System.nanoTime();
        refresh();
        ExecTime.show(this, action, start);
    }

    // reload the orders and show only the ones that match the search text and the dates
    @Override
    public void refresh() {
        String query = searchField.getText().trim().toLowerCase();

        // read the dates only when the date filter is on
        LocalDate from = null;
        LocalDate to = null;
        if (useDates.isSelected()) {
            from = fromPicker.getDate();
            to = toPicker.getDate();
            // if the manager chose the dates in the wrong order, we use them the other way
            if (from.isAfter(to)) {
                LocalDate temp = from;
                from = to;
                to = temp;
            }
        }

        List<Order> orders = service.getAllOrders();
        List<Object[]> rows = new ArrayList<>();
        double total = 0;
        for (int i = orders.size() - 1; i >= 0; i--) { // newest first
            Order o = orders.get(i);
            // skip the orders that are outside the dates (both dates are included)
            if (from != null) {
                LocalDate day = o.getCreatedAt().toLocalDate();
                if (day.isBefore(from) || day.isAfter(to)) {
                    continue;
                }
            }
            // join all the text of the order so we can search in it
            String haystack = ("#" + o.getId() + " " + o.getCustomerName() + " " + o.getItemsSummary() + " "
                    + o.getStatusLabel() + " " + o.getStaffName() + " " + refundReasons(o)).toLowerCase();
            // skip the orders that do not match the search
            if (!query.isEmpty() && !haystack.contains(query)) {
                continue;
            }
            rows.add(new Object[]{"#" + o.getId(), o.getCreatedAt().format(Theme.DATE_TIME), o.getCustomerName(),
                    o.getItemsSummary(), Theme.peso(o.getTotal()),
                    o.getRefundedAmount() > 0 ? Theme.peso(o.getRefundedAmount()) : "-",
                    processTime(o), o.getStatusLabel()});
            // only the completed orders count as sales (after the refunds are taken out)
            if (o.getStatus() == OrderStatus.COMPLETED) {
                total += o.getNetTotal();
            }
        }
        paged.setRows(rows);
        countLabel.setText("   " + rows.size() + " transaction(s)  |  Net sales (after refunds): " + Theme.peso(total));
    }

    // join the reasons of all the refunds of an order (so the search box can find them)
    private static String refundReasons(Order o) {
        StringBuilder sb = new StringBuilder();
        for (Refund refund : o.getRefunds()) {
            sb.append(refund.getReason()).append(' ');
        }
        return sb.toString();
    }

    // how long the order took, from the time it was made until it was completed
    // orders that are not completed show "-"
    private static String processTime(Order o) {
        if (o.getStatus() != OrderStatus.COMPLETED || o.getCompletedAt() == null) {
            return "-";
        }
        long seconds = Math.max(0, Duration.between(o.getCreatedAt(), o.getCompletedAt()).getSeconds());
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;
        if (hours > 0) {
            return hours + " h " + minutes + " min";
        }
        if (minutes > 0) {
            return minutes + " min " + secs + " s";
        }
        return secs + " s";
    }
}
