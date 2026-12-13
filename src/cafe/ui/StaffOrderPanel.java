package cafe.ui;

import cafe.model.Category;
import cafe.model.MenuItem;
import cafe.model.Order;
import cafe.model.OrderLine;
import cafe.model.OrderStatus;
import cafe.service.CafeService;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

// This class is the screen for the Cafe Staff (one page).
// The top part has the menu cards and the order being made.
// The bottom part has the live order queue and the recently completed stack.
class StaffOrderPanel extends JPanel implements Refreshable {
    // the service we use to get and change the data
    private final CafeService service;

    // menu
    // the grid that holds the menu cards (4 in a row)
    private final JPanel menuGrid = new JPanel(new GridLayout(0, 4, 8, 8));
    private Category categoryFilter = null; // null = show all

    // current order
    // the items in the order we are making
    private final List<OrderLine> currentLines = new ArrayList<>();
    private final DefaultTableModel orderModel = Theme.readOnlyModel("Item", "Qty", "Price");
    private final JTable orderTable = Theme.createTable(orderModel);
    private final JTextField customerField = new JTextField();
    private final JLabel orderIdLabel = new JLabel();
    private final JLabel subtotalLabel = new JLabel("", SwingConstants.RIGHT);
    private final JLabel taxTitleLabel = new JLabel();
    private final JLabel taxLabel = new JLabel("", SwingConstants.RIGHT);
    private final JLabel totalLabel = new JLabel("", SwingConstants.RIGHT);

    // live queue (preparing orders first, then the waiting queue in order)
    private final DefaultTableModel queueModel =
            Theme.readOnlyModel("Position", "Order ID", "Customer", "Items", "Total", "Status");
    private final JTable queueTable = Theme.createTable(queueModel);
    // the orders in the same order as the rows of the table
    private final List<Order> queueRows = new ArrayList<>();

    // recently completed (the stack)
    private final DefaultTableModel doneModel =
            Theme.readOnlyModel("Order ID", "Customer", "Total", "Time");
    private final JTable doneTable = Theme.createTable(doneModel);
    private final JLabel topOfStackLabel = new JLabel();

    // the label at the bottom that shows messages
    private final JLabel statusLabel = new JLabel(" ");

    // make the whole staff screen
    StaffOrderPanel(CafeService service) {
        super(new BorderLayout(10, 10));
        this.service = service;
        setBorder(Theme.pad(10));

        // top part: menu on the left, current order on the right
        JPanel top = new JPanel(new BorderLayout(10, 10));
        top.add(buildMenuSection(), BorderLayout.CENTER);
        top.add(buildOrderSection(), BorderLayout.EAST);

        // bottom part: queue on the left, completed stack on the right
        JPanel bottom = new JPanel(new BorderLayout(10, 10));
        bottom.add(buildQueueSection(), BorderLayout.CENTER);
        bottom.add(buildCompletedSection(), BorderLayout.EAST);

        // top and bottom share the space equally
        JPanel center = new JPanel(new GridLayout(2, 1, 0, 10));
        center.add(top);
        center.add(bottom);
        add(center, BorderLayout.CENTER);

        statusLabel.setForeground(Theme.GREEN);
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD));
        add(statusLabel, BorderLayout.SOUTH);

        refresh();
    }

    // reload everything on the screen
    @Override
    public void refresh() {
        reloadMenu();
        reloadOrder();
        reloadQueue();
        reloadCompleted();
    }

    // ------------------------------------------------------------------ menu

    // make the menu section with the filter buttons and the cards
    private JPanel buildMenuSection() {
        JPanel section = new JPanel(new BorderLayout(0, 8));
        section.setBorder(Theme.titled("Menu"));

        // filter buttons: ALL and one for each category
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        ButtonGroup group = new ButtonGroup();
        addFilter(filters, group, "ALL", null).setSelected(true);
        for (Category category : Category.values()) {
            addFilter(filters, group, category.getLabel().toUpperCase(), category);
        }
        section.add(filters, BorderLayout.NORTH);

        // the cards are inside a scroll pane
        menuGrid.setBorder(Theme.pad(2));
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.add(menuGrid, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(wrapper);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        section.add(scroll, BorderLayout.CENTER);
        return section;
    }

    // make one filter button, when it is clicked we show only that category
    private JToggleButton addFilter(JPanel row, ButtonGroup group, String text, Category category) {
        JToggleButton button = new JToggleButton(text);
        button.setFocusPainted(false);
        button.addActionListener(e -> {
            categoryFilter = category;
            long start = System.nanoTime();
            reloadMenu();
            ExecTime.show(this, "Menu filter", start);
        });
        group.add(button);
        row.add(button);
        return button;
    }

    // show the menu cards again using the filter
    private void reloadMenu() {
        menuGrid.removeAll();
        for (MenuItem item : service.getMenu()) {
            if (categoryFilter == null || item.getCategory() == categoryFilter) {
                menuGrid.add(new MenuCard(item, "+", this::addToOrder));
            }
        }
        menuGrid.revalidate();
        menuGrid.repaint();
    }

    // ----------------------------------------------------------- current order

    // make the current order section with the table, the totals, and the buttons
    private JPanel buildOrderSection() {
        JPanel section = new JPanel(new BorderLayout(0, 8));
        section.setBorder(Theme.titled("Current Order"));
        section.setPreferredSize(new Dimension(390, 0));

        // top: the order id and the customer name box
        orderIdLabel.setFont(orderIdLabel.getFont().deriveFont(Font.BOLD));
        JPanel customerRow = new JPanel(new BorderLayout(6, 0));
        customerRow.add(new JLabel("Customer Name:"), BorderLayout.WEST);
        customerRow.add(customerField, BorderLayout.CENTER);
        JPanel header = new JPanel(new GridLayout(2, 1, 0, 6));
        header.add(orderIdLabel);
        header.add(customerRow);
        section.add(header, BorderLayout.NORTH);

        // middle: the table of items
        Theme.setColumnWidths(orderTable, 190, 40, 90);
        section.add(new JScrollPane(orderTable), BorderLayout.CENTER);

        // buttons to change the quantity of the selected item
        JButton minus = new JButton("-");
        JButton plus = new JButton("+");
        JButton remove = new JButton("Remove");
        minus.addActionListener(e -> changeQuantity(-1));
        plus.addActionListener(e -> changeQuantity(1));
        remove.addActionListener(e -> removeSelectedLine());
        JPanel quantityRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        quantityRow.add(new JLabel("Selected item:"));
        quantityRow.add(minus);
        quantityRow.add(plus);
        quantityRow.add(remove);

        // the subtotal, the tax, and the total
        totalLabel.setFont(totalLabel.getFont().deriveFont(Font.BOLD, 16f));
        JLabel totalTitle = new JLabel("TOTAL:");
        totalTitle.setFont(totalTitle.getFont().deriveFont(Font.BOLD, 16f));
        JPanel totals = new JPanel(new GridLayout(3, 2, 0, 2));
        totals.add(new JLabel("SUBTOTAL:"));
        totals.add(subtotalLabel);
        totals.add(taxTitleLabel);
        totals.add(taxLabel);
        totals.add(totalTitle);
        totals.add(totalLabel);

        // the cancel and enqueue buttons
        JButton cancel = new JButton("CANCEL");
        JButton enqueue = new JButton("CHECKOUT");
        enqueue.setFont(enqueue.getFont().deriveFont(Font.BOLD));
        cancel.addActionListener(e -> clearOrder());
        enqueue.addActionListener(e -> enqueueOrder());
        JPanel buttons = new JPanel(new GridLayout(1, 2, 8, 0));
        buttons.add(cancel);
        buttons.add(enqueue);

        // bottom: put the quantity buttons, the totals, and the buttons together
        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.add(quantityRow, BorderLayout.NORTH);
        south.add(totals, BorderLayout.CENTER);
        south.add(buttons, BorderLayout.SOUTH);
        section.add(south, BorderLayout.SOUTH);
        return section;
    }

    // add an item to the current order
    // if it is already there, we only add 1 to the quantity
    private void addToOrder(MenuItem item) {
        for (OrderLine line : currentLines) {
            if (line.getItemName().equals(item.getName())) {
                line.addQuantity(1);
                reloadOrder();
                return;
            }
        }
        currentLines.add(new OrderLine(item, 1));
        reloadOrder();
    }

    // add or subtract the quantity of the selected item
    // if the quantity becomes 0 or less, the item is removed
    private void changeQuantity(int change) {
        int row = orderTable.getSelectedRow();
        if (row < 0) {
            Theme.info(this, "Select an item in the current order first.");
            return;
        }
        OrderLine line = currentLines.get(row);
        if (line.getQuantity() + change <= 0) {
            currentLines.remove(row);
        } else {
            line.addQuantity(change);
        }
        reloadOrder();
        // keep the same row selected
        if (row < currentLines.size()) {
            orderTable.setRowSelectionInterval(row, row);
        }
    }

    // remove the selected item from the current order
    private void removeSelectedLine() {
        int row = orderTable.getSelectedRow();
        if (row < 0) {
            Theme.info(this, "Select an item in the current order first.");
            return;
        }
        currentLines.remove(row);
        reloadOrder();
    }

    // clear the current order and the customer name
    private void clearOrder() {
        currentLines.clear();
        customerField.setText("");
        reloadOrder();
    }

    // ENQUEUE: the order goes to the back of the waiting queue
    private void enqueueOrder() {
        try {
            long start = System.nanoTime();
            Order order = service.placeOrder(customerField.getText(), currentLines);
            // the new order is last, so its position is the size of the queue
            int position = service.getWaitingOrders().size();
            currentLines.clear();
            customerField.setText("");
            reloadOrder();
            reloadQueue();
            say("Order #" + order.getId() + " enqueued at position " + position + ".");
            ExecTime.show(this, "Checkout (enqueue)", start);
        } catch (IllegalArgumentException ex) {
            Theme.error(this, ex.getMessage());
        }
    }

    // update the order table, the order id, and the totals
    private void reloadOrder() {
        orderModel.setRowCount(0);
        double subtotal = 0;
        for (OrderLine line : currentLines) {
            orderModel.addRow(new Object[]{line.getItemName(), line.getQuantity(), Theme.peso(line.getSubtotal())});
            subtotal += line.getSubtotal();
        }
        double rate = service.getSettings().getTaxRate();
        double tax = Math.round(subtotal * rate) / 100.0;
        orderIdLabel.setText("Order ID: #" + service.getNextOrderId());
        subtotalLabel.setText(Theme.peso(subtotal));
        taxTitleLabel.setText("TAX (" + Theme.percent(rate) + "):");
        taxLabel.setText(Theme.peso(tax));
        totalLabel.setText(Theme.peso(subtotal + tax));
    }

    // ------------------------------------------------------------- live queue

    // make the queue section with the table and the buttons
    private JPanel buildQueueSection() {
        JPanel section = new JPanel(new BorderLayout(0, 8));
        section.setBorder(Theme.titled("Live Order Queue  (Queue: first in, first out)"));

        Theme.setColumnWidths(queueTable, 70, 80, 140, 320, 90, 100);
        // make the status text bold, and orange if the order is preparing
        queueTable.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                           boolean focused, int row, int column) {
                Component cell = super.getTableCellRendererComponent(table, value, selected, focused, row, column);
                cell.setFont(cell.getFont().deriveFont(Font.BOLD));
                if (!selected) {
                    cell.setForeground("PREPARING".equals(value) ? Theme.ORANGE : Color.DARK_GRAY);
                }
                return cell;
            }
        });
        section.add(new JScrollPane(queueTable), BorderLayout.CENTER);

        // the buttons under the table
        JButton dequeue = new JButton("PREPARING");
        JButton complete = new JButton("MARK COMPLETE");
        JButton cancel = new JButton("CANCEL ORDER");
        dequeue.addActionListener(e -> dequeueNext());
        complete.addActionListener(e -> completeSelected());
        cancel.addActionListener(e -> cancelSelected());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.add(dequeue);
        buttons.add(complete);
        buttons.add(cancel);
        section.add(buttons, BorderLayout.SOUTH);
        return section;
    }

    // update the queue table: preparing orders first, then the waiting orders
    private void reloadQueue() {
        queueRows.clear();
        queueModel.setRowCount(0);
        for (Order order : service.getPreparingOrders()) {
            addQueueRow("-", order, "PREPARING");
        }
        int position = 1;
        for (Order order : service.getWaitingOrders()) {
            addQueueRow(String.valueOf(position++), order, "WAITING");
        }
    }

    // add one row to the queue table and remember the order
    private void addQueueRow(String position, Order order, String status) {
        queueRows.add(order);
        queueModel.addRow(new Object[]{position, "#" + order.getId(), order.getCustomerName(),
                order.getItemsSummary(), Theme.peso(order.getTotal()), status});
    }

    // get the order of the selected row (null if nothing is selected)
    private Order selectedQueueOrder() {
        int row = queueTable.getSelectedRow();
        return row < 0 ? null : queueRows.get(row);
    }

    // DEQUEUE: only the first waiting order can be taken
    private void dequeueNext() {
        try {
            long start = System.nanoTime();
            Order order = service.dequeueNext();
            reloadQueue();
            say("Order #" + order.getId() + " (" + order.getCustomerName() + ") is now being prepared.");
            ExecTime.show(this, "Preparing (dequeue)", start);
        } catch (IllegalStateException ex) {
            Theme.info(this, ex.getMessage());
        }
    }

    // MARK COMPLETE: push the selected preparing order onto the completed stack
    private void completeSelected() {
        Order order = selectedQueueOrder();
        if (order == null) {
            Theme.info(this, "Select a PREPARING order in the queue first.");
            return;
        }
        try {
            long start = System.nanoTime();
            service.completeOrder(order);
            reloadQueue();
            reloadCompleted();
            say("Order #" + order.getId() + " completed.");
            ExecTime.show(this, "Mark Complete (push)", start);
        } catch (IllegalStateException ex) {
            Theme.info(this, "Only PREPARING orders can be completed. "
                    + "Use DEQUEUE NEXT to start the next waiting order.");
        }
    }

    // cancel the selected order, but only if it is still waiting
    private void cancelSelected() {
        Order order = selectedQueueOrder();
        if (order == null) {
            Theme.info(this, "Select a WAITING order in the queue first.");
            return;
        }
        if (order.getStatus() != OrderStatus.WAITING) {
            Theme.info(this, "Only WAITING orders can be cancelled.");
            return;
        }
        // ask first before cancelling
        if (!Theme.confirm(this, "Cancel order #" + order.getId() + " for " + order.getCustomerName() + "?")) {
            return;
        }
        try {
            long start = System.nanoTime();
            service.cancelOrder(order);
            reloadQueue();
            say("Order #" + order.getId() + " was cancelled.");
            ExecTime.show(this, "Cancel order", start);
        } catch (IllegalStateException ex) {
            Theme.error(this, ex.getMessage());
        }
    }

    // ----------------------------------------------------- recently completed

    // make the completed section with the table and the undo button
    private JPanel buildCompletedSection() {
        JPanel section = new JPanel(new BorderLayout(0, 8));
        section.setBorder(Theme.titled("Recently Completed  (Stack: last in, first out)"));
        section.setPreferredSize(new Dimension(390, 0));

        // show which order is on top of the stack
        topOfStackLabel.setFont(topOfStackLabel.getFont().deriveFont(Font.BOLD));
        section.add(topOfStackLabel, BorderLayout.NORTH);

        Theme.setColumnWidths(doneTable, 70, 120, 90, 90);
        section.add(new JScrollPane(doneTable), BorderLayout.CENTER);

        JButton undo = new JButton("UNDO LAST");
        undo.addActionListener(e -> undoLast());
        // the refund button opens the refund window (a manager code is needed to finish a refund)
        JButton refund = new JButton("REFUND");
        refund.setToolTipText("Refund a paid order (needs a manager code)");
        refund.addActionListener(e -> openRefund());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.add(undo);
        buttons.add(refund);
        section.add(buttons, BorderLayout.SOUTH);
        return section;
    }

    // update the completed table and the top of the stack label
    private void reloadCompleted() {
        doneModel.setRowCount(0);
        List<Order> stack = service.getRecentlyCompleted(); // top of the stack first
        for (Order order : stack) {
            doneModel.addRow(new Object[]{"#" + order.getId(), order.getCustomerName(),
                    Theme.peso(order.getTotal()), order.getCompletedAt().format(Theme.SHORT_TIME)});
        }
        topOfStackLabel.setText(stack.isEmpty()
                ? "Top of stack: (empty)"
                : "Top of stack: #" + stack.get(0).getId() + " - " + stack.get(0).getCustomerName());
    }

    // POP: take the newest completed order off the stack and put it back to preparing
    private void undoLast() {
        List<Order> stack = service.getRecentlyCompleted();
        if (stack.isEmpty()) {
            Theme.info(this, "There are no completed orders to undo.");
            return;
        }
        Order top = stack.get(0);
        // ask first before undoing
        if (!Theme.confirm(this, "Undo completed order #" + top.getId() + " (" + top.getCustomerName()
                + ")?\nIt will be removed from the stack and moved back to PREPARING.")) {
            return;
        }
        try {
            long start = System.nanoTime();
            service.undoLastCompleted();
            reloadQueue();
            reloadCompleted();
            say("Order #" + top.getId() + " moved back to Preparing.");
            ExecTime.show(this, "Undo Last (pop)", start);
        } catch (IllegalStateException ex) {
            Theme.error(this, ex.getMessage());
        }
    }

    // open the refund window, when it closes we reload the screen and show the result
    private void openRefund() {
        new RefundDialog(SwingUtilities.getWindowAncestor(this), service, this::say).setVisible(true);
        reloadCompleted();
    }

    // add the execution time after the message at the bottom (used when there is no left menu)
    void showTime(String action, String time) {
        String message = statusLabel.getText().split("Execution time")[0].trim();
        statusLabel.setText(message + "   Execution time - " + action + ": " + time);
    }

    // show a message in the label at the bottom
    private void say(String message) {
        statusLabel.setText(message);
    }
}