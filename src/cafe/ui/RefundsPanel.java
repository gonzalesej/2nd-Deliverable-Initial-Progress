package cafe.ui;

import cafe.model.Order;
import cafe.model.Refund;
import cafe.service.CafeService;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// This class is the Refunds tab for the manager.
// It shows every refund that was given (who asked, who approved, and why), with a search box
// and a date range calendar. Here each manager also sets his own manager code for approving refunds.
// Only the roles that are allowed to open the transaction history can see this tab.
class RefundsPanel extends JPanel implements Refreshable {
    // the service we use to get the refunds
    private final CafeService service;
    // the box where the manager types the search text
    private final JTextField searchField = new JTextField(24);
    // the check box that turns the date filter on or off
    private final JCheckBox useDates = new JCheckBox("Filter by date");
    // the two calendars: the first day and the last day
    private final DatePickerField fromPicker = new DatePickerField(LocalDate.now().minusDays(6));
    private final DatePickerField toPicker = new DatePickerField(LocalDate.now());
    // the label that shows how many refunds were found
    private final JLabel countLabel = new JLabel(" ");
    // the label that tells if this manager has a manager code
    private final JLabel codeLabel = new JLabel(" ");
    // the table that shows 12 rows per page
    private final PagedTable paged = new PagedTable(12, "Refund", "Date/Time", "Order", "Customer",
            "Items Refunded", "Amount", "Reason", "Requested By", "Approved By");

    // make the whole refunds screen
    RefundsPanel(CafeService service) {
        super(new BorderLayout(10, 10));
        this.service = service;
        setBorder(Theme.pad(12));

        // first row: the title, the search box, and the count
        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchRow.add(Theme.sectionTitle("REFUND HISTORY"));
        searchRow.add(Box.createHorizontalStrut(20));
        searchRow.add(new JLabel("Search:"));
        searchRow.add(searchField);
        searchRow.add(countLabel);

        // second row: the date filter with the two calendars and quick buttons
        JButton today = new JButton("Today");
        today.addActionListener(e -> setRange(LocalDate.now(), LocalDate.now()));
        JButton week = new JButton("Last 7 Days");
        week.addActionListener(e -> setRange(LocalDate.now().minusDays(6), LocalDate.now()));
        JButton month = new JButton("This Month");
        month.addActionListener(e -> setRange(LocalDate.now().withDayOfMonth(1), LocalDate.now()));
        JPanel dateRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        dateRow.add(useDates);
        dateRow.add(new JLabel("From:"));
        dateRow.add(fromPicker);
        dateRow.add(new JLabel("To:"));
        dateRow.add(toPicker);
        dateRow.add(today);
        dateRow.add(week);
        dateRow.add(month);

        // third row: the manager code of the manager who is logged in
        JButton setCode = new JButton("Set / Change My Manager Code");
        setCode.addActionListener(e -> changeMyCode());
        JPanel codeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        codeRow.add(setCode);
        codeRow.add(codeLabel);

        JPanel top = new JPanel(new GridLayout(3, 1, 0, 6));
        top.add(searchRow);
        top.add(dateRow);
        top.add(codeRow);
        add(top, BorderLayout.NORTH);

        // the table in the middle
        Theme.setColumnWidths(paged.getTable(), 60, 150, 70, 110, 220, 90, 190, 110, 110);
        add(paged, BorderLayout.CENTER);

        // search again every time the text, the check box, or a date changes
        Theme.onChange(searchField, this::refresh);
        useDates.addActionListener(e -> refresh());
        fromPicker.onChange(this::refresh);
        toPicker.onChange(this::refresh);
        refresh();
    }

    // change both calendars, turn the date filter on, and show the refunds
    private void setRange(LocalDate from, LocalDate to) {
        useDates.setSelected(true);
        // we change the dates without the listener running twice
        fromPicker.onChange(null);
        toPicker.onChange(null);
        fromPicker.setDate(from);
        toPicker.setDate(to);
        fromPicker.onChange(this::refresh);
        toPicker.onChange(this::refresh);
        refresh();
    }

    // reload the refunds and show only the ones that match the search text and the dates
    @Override
    public void refresh() {
        String query = searchField.getText().trim().toLowerCase().replace("#", "");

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

        List<Object[]> rows = new ArrayList<>();
        double total = 0;
        for (Refund refund : service.getRefunds()) { // newest first
            // skip the refunds that are outside the dates (both dates are included)
            if (from != null) {
                LocalDate day = refund.getRefundedAt().toLocalDate();
                if (day.isBefore(from) || day.isAfter(to)) {
                    continue;
                }
            }
            Order order = service.getOrderOfRefund(refund);
            String customer = order == null ? "-" : order.getCustomerName();
            // join all the text of the refund so we can search in it
            String haystack = (refund.getId() + " " + refund.getOrderId() + " " + customer + " "
                    + refund.getItemsSummary() + " " + refund.getReason() + " " + refund.getRequestedBy() + " "
                    + refund.getApprovedBy()).toLowerCase();
            if (!query.isEmpty() && !haystack.contains(query)) {
                continue;
            }
            rows.add(new Object[]{"R-" + refund.getId(), refund.getRefundedAt().format(Theme.DATE_TIME),
                    "#" + refund.getOrderId(), customer, refund.getItemsSummary(), Theme.peso(refund.getTotal()),
                    refund.getReason(), refund.getRequestedBy(), refund.getApprovedBy()});
            total += refund.getTotal();
        }
        paged.setRows(rows);
        countLabel.setText("   " + rows.size() + " refund(s)  |  Total refunded: " + Theme.peso(total));

        // tell the manager if he still has no code
        boolean hasCode = service.currentManagerHasCode();
        codeLabel.setText(hasCode ? "Your manager code is set." : "You have not set a manager code yet. "
                + "Staff cannot get refunds approved by you until you set one.");
        codeLabel.setForeground(hasCode ? Theme.GREEN : Theme.RED);
    }

    // the manager types a new manager code two times, and we save it
    private void changeMyCode() {
        JPasswordField first = new JPasswordField(12);
        JPasswordField second = new JPasswordField(12);
        JPanel panel = new JPanel(new GridLayout(0, 1, 0, 6));
        panel.add(new JLabel("New manager code (4 to 8 digits):"));
        panel.add(first);
        panel.add(new JLabel("Type it again:"));
        panel.add(second);
        panel.add(new JLabel("The staff will ask you to type this code to approve a refund."));
        int result = JOptionPane.showConfirmDialog(this, panel, "My Manager Code",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        String code = new String(first.getPassword());
        String again = new String(second.getPassword());
        first.setText("");
        second.setText("");
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        if (!code.equals(again)) {
            Theme.error(this, "The two codes are not the same.");
            return;
        }
        try {
            service.setMyManagerCode(code);
            refresh();
            Theme.info(this, "Your manager code was saved.");
        } catch (IllegalArgumentException | IllegalStateException ex) {
            Theme.error(this, ex.getMessage());
        }
    }
}
