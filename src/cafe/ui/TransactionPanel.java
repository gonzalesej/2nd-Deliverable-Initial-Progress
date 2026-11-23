package cafe.ui;

import cafe.model.Order;
import cafe.service.CafeService;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

// This class is the Transactions tab for the manager.
// It shows every order that was recorded, with a search box and pages.
class TransactionPanel extends JPanel implements Refreshable {
    // the service we use to get the orders
    private final CafeService service;
    // the box where the manager types the search text
    private final JTextField searchField = new JTextField(30);
    // the label that shows how many transactions were found
    private final JLabel countLabel = new JLabel(" ");
    // the table that shows 12 rows per page
    private final PagedTable paged = new PagedTable(12, "ID", "Date/Time", "Customer", "Items", "Amount", "Status");

    // make the whole transactions screen
    TransactionPanel(CafeService service) {
        super(new BorderLayout(10, 10));
        this.service = service;
        setBorder(Theme.pad(12));

        // top row: the title, the search box, and the count
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.add(Theme.sectionTitle("TRANSACTION HISTORY"));
        top.add(Box.createHorizontalStrut(20));
        top.add(new JLabel("Search:"));
        top.add(searchField);
        top.add(countLabel);
        add(top, BorderLayout.NORTH);

        // the table in the middle
        Theme.setColumnWidths(paged.getTable(), 70, 170, 150, 380, 100, 100);
        add(paged, BorderLayout.CENTER);

        // search again every time the text changes
        Theme.onChange(searchField, this::refresh);
        refresh();
    }

    // reload the orders and show only the ones that match the search text
    @Override
    public void refresh() {
        String query = searchField.getText().trim().toLowerCase();
        List<Order> orders = service.getAllOrders();
        List<Object[]> rows = new ArrayList<>();
        for (int i = orders.size() - 1; i >= 0; i--) { // newest first
            Order o = orders.get(i);
            // join all the text of the order so we can search in it
            String haystack = ("#" + o.getId() + " " + o.getCustomerName() + " " + o.getItemsSummary() + " "
                    + o.getStatus().getLabel() + " " + o.getStaffName()).toLowerCase();
            // skip the orders that do not match the search
            if (!query.isEmpty() && !haystack.contains(query)) {
                continue;
            }
            rows.add(new Object[]{"#" + o.getId(), o.getCreatedAt().format(Theme.DATE_TIME), o.getCustomerName(),
                    o.getItemsSummary(), Theme.peso(o.getTotal()), o.getStatus().getLabel()});
        }
        paged.setRows(rows);
        countLabel.setText("   " + rows.size() + " transaction(s)");
    }
}