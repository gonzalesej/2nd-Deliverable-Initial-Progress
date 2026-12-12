package cafe.ui;

import cafe.model.Order;
import cafe.model.OrderLine;
import cafe.model.Refund;
import cafe.service.CafeService;
import cafe.service.InvalidManagerCodeException;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// This class is the content of the refund window, where the cafe staff asks for a refund of an order
// that was already paid.
// Steps: find the order, choose the items and how many to refund, write the reason,
// then a manager types the manager code to approve it. Without the right code nothing is refunded.
// (RefundDialog only puts this panel inside a window.)
class RefundPanel extends JPanel {
    // how many times the manager can type a wrong code before the request is cancelled
    private static final int MAX_TRIES = 3;

    // the service we use to find the orders and to do the refund
    private final CafeService service;
    // this runs after a refund was done (so the screen behind can show a message)
    private final java.util.function.Consumer<String> onDone;

    // the box where the staff types the order number or the customer name
    private final JTextField searchField = new JTextField(24);
    // the table of the paid orders that can still be refunded
    private final DefaultTableModel ordersModel =
            Theme.readOnlyModel("Order", "Completed", "Customer", "Items", "Paid", "Refunded");
    private final JTable ordersTable = Theme.createTable(ordersModel);
    // the orders in the same order as the rows of the table
    private final List<Order> shownOrders = new ArrayList<>();

    // the table of the items of the chosen order (the last column can be edited)
    private final DefaultTableModel itemsModel = new DefaultTableModel(
            new String[]{"Item", "Unit Price", "Bought", "Already Refunded", "Can Refund", "Refund Qty"}, 0) {
        // only the "Refund Qty" column can be edited, and only if something can still be refunded
        @Override
        public boolean isCellEditable(int row, int column) {
            return column == 5 && (Integer) getValueAt(row, 4) > 0;
        }

        // the last column is a number
        @Override
        public Class<?> getColumnClass(int column) {
            return column >= 2 ? Integer.class : String.class;
        }

        // keep the number between 0 and the quantity that can be refunded
        @Override
        public void setValueAt(Object value, int row, int column) {
            if (column == 5) {
                int max = (Integer) getValueAt(row, 4);
                int qty = value instanceof Integer ? (Integer) value : 0;
                super.setValueAt(Math.max(0, Math.min(max, qty)), row, column);
                updateAmount();
            } else {
                super.setValueAt(value, row, column);
            }
        }
    };
    private final JTable itemsTable = Theme.createTable(itemsModel);
    // the order that is chosen now (null if none)
    private Order chosen;

    // the reason of the refund (the staff can pick one or type his own)
    private final JComboBox<String> reasonBox = new JComboBox<>(new String[]{"", "Wrong item served",
            "Item quality problem", "Customer changed mind", "Duplicate charge", "Other"});
    // the label that shows how much money goes back to the customer
    private final JLabel amountLabel = new JLabel(Theme.peso(0));

    // make the refund screen
    RefundPanel(CafeService service, java.util.function.Consumer<String> onDone) {
        super(new BorderLayout(10, 10));
        this.service = service;
        this.onDone = onDone;
        setBorder(Theme.pad(12));

        // top: the search row and a short help text
        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchRow.add(new JLabel("Find the paid order (order # or customer name):"));
        searchRow.add(searchField);
        JLabel help = new JLabel("A manager must type the manager code to approve the refund.");
        help.setForeground(Color.GRAY);
        JPanel top = new JPanel(new BorderLayout(0, 4));
        top.add(searchRow, BorderLayout.NORTH);
        top.add(help, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        // middle: the orders (top) and the items of the chosen order (bottom)
        Theme.setColumnWidths(ordersTable, 70, 150, 130, 330, 90, 90);
        JPanel ordersBox = new JPanel(new BorderLayout());
        ordersBox.setBorder(Theme.titled("1. Choose the paid order"));
        ordersBox.add(new JScrollPane(ordersTable), BorderLayout.CENTER);

        Theme.setColumnWidths(itemsTable, 240, 90, 70, 120, 90, 90);
        JButton everything = new JButton("Refund Everything Left");
        everything.addActionListener(e -> fillEverything());
        JPanel itemsBox = new JPanel(new BorderLayout(0, 6));
        itemsBox.setBorder(Theme.titled("2. Choose the items to refund (double-click the Refund Qty)"));
        itemsBox.add(new JScrollPane(itemsTable), BorderLayout.CENTER);
        JPanel itemsButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        itemsButtons.add(everything);
        itemsBox.add(itemsButtons, BorderLayout.SOUTH);

        JPanel middle = new JPanel(new GridLayout(2, 1, 0, 10));
        middle.add(ordersBox);
        middle.add(itemsBox);
        add(middle, BorderLayout.CENTER);

        // bottom: the reason, the amount, and the buttons
        reasonBox.setEditable(true);
        JPanel reasonRow = new JPanel(new BorderLayout(8, 0));
        reasonRow.add(new JLabel("3. Reason:"), BorderLayout.WEST);
        reasonRow.add(reasonBox, BorderLayout.CENTER);
        amountLabel.setFont(amountLabel.getFont().deriveFont(Font.BOLD, 16f));
        amountLabel.setForeground(Theme.RED);
        JPanel amountRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        amountRow.add(new JLabel("Money to give back (tax included):"));
        amountRow.add(amountLabel);

        JButton request = new JButton("REQUEST REFUND  (manager code needed)");
        request.setFont(request.getFont().deriveFont(Font.BOLD));
        request.addActionListener(e -> requestRefund());
        JButton close = new JButton("Close");
        close.addActionListener(e -> closeWindow());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(close);
        buttons.add(request);

        JPanel south = new JPanel(new GridLayout(3, 1, 0, 8));
        south.add(reasonRow);
        south.add(amountRow);
        south.add(buttons);
        add(south, BorderLayout.SOUTH);

        // search again every time the text changes, and show the items when an order is chosen
        Theme.onChange(searchField, this::reloadOrders);
        ordersTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                chooseOrder();
            }
        });

        reloadOrders();
        setPreferredSize(new Dimension(940, 720));
    }

    // close the window that holds this panel
    private void closeWindow() {
        Window window = SwingUtilities.getWindowAncestor(this);
        if (window != null) {
            window.dispose();
        }
    }

    // show the paid orders that match the search text
    private void reloadOrders() {
        shownOrders.clear();
        ordersModel.setRowCount(0);
        for (Order order : service.findRefundableOrders(searchField.getText())) {
            shownOrders.add(order);
            ordersModel.addRow(new Object[]{"#" + order.getId(), order.getCompletedAt().format(Theme.DATE_TIME),
                    order.getCustomerName(), order.getItemsSummary(), Theme.peso(order.getTotal()),
                    order.getRefundedAmount() > 0 ? Theme.peso(order.getRefundedAmount()) : "-"});
        }
        chosen = null;
        itemsModel.setRowCount(0);
        updateAmount();
    }

    // the staff clicked an order: show its items
    private void chooseOrder() {
        stopEditing();
        int row = ordersTable.getSelectedRow();
        chosen = row < 0 || row >= shownOrders.size() ? null : shownOrders.get(row);
        itemsModel.setRowCount(0);
        if (chosen != null) {
            for (OrderLine line : chosen.getLines()) {
                itemsModel.addRow(new Object[]{line.getItemName(), Theme.peso(line.getUnitPrice()),
                        line.getQuantity(), chosen.getRefundedQuantity(line.getItemName()),
                        chosen.getRefundableQuantity(line), 0});
            }
        }
        updateAmount();
    }

    // put the biggest quantity in every row
    private void fillEverything() {
        stopEditing();
        for (int row = 0; row < itemsModel.getRowCount(); row++) {
            itemsModel.setValueAt(itemsModel.getValueAt(row, 4), row, 5);
        }
    }

    // finish the typing in the table (so the last number is not lost)
    private void stopEditing() {
        if (itemsTable.isEditing()) {
            itemsTable.getCellEditor().stopCellEditing();
        }
    }

    // read the quantities from the table (only the items with more than 0)
    private Map<String, Integer> chosenQuantities() {
        Map<String, Integer> map = new HashMap<>();
        for (int row = 0; row < itemsModel.getRowCount(); row++) {
            int qty = (Integer) itemsModel.getValueAt(row, 5);
            if (qty > 0) {
                map.put((String) itemsModel.getValueAt(row, 0), qty);
            }
        }
        return map;
    }

    // update the label with the money to give back
    private void updateAmount() {
        Map<String, Integer> qty = chosenQuantities();
        if (chosen == null || qty.isEmpty()) {
            amountLabel.setText(Theme.peso(0));
            return;
        }
        try {
            amountLabel.setText(Theme.peso(service.calculateRefundAmount(chosen, qty)));
        } catch (IllegalArgumentException ex) {
            amountLabel.setText("-");
        }
    }

    // the staff clicked REQUEST REFUND: check the choice, ask for the manager code, and do the refund
    private void requestRefund() {
        stopEditing();
        if (chosen == null) {
            Theme.info(this, "Choose the paid order first.");
            return;
        }
        Map<String, Integer> quantities = chosenQuantities();
        if (quantities.isEmpty()) {
            Theme.info(this, "Type how many of each item to refund in the Refund Qty column.");
            return;
        }
        Object typed = reasonBox.getEditor().getItem();
        String reason = typed == null ? "" : typed.toString().trim();
        if (reason.length() < 3) {
            Theme.info(this, "Write or choose the reason for the refund.");
            return;
        }

        // the manager has some tries to type the right code
        for (int attempt = 1; attempt <= MAX_TRIES; attempt++) {
            String code = askManagerCode(attempt);
            if (code == null) {
                return; // the manager cancelled
            }
            try {
                Refund refund = service.requestRefund(chosen, quantities, reason, code);
                String message = "Refund #" + refund.getId() + " for Order #" + refund.getOrderId()
                        + " approved by " + refund.getApprovedBy() + ".";
                JOptionPane.showMessageDialog(this, message + "\nGive the customer back: "
                        + Theme.peso(refund.getTotal()), "Refund approved", JOptionPane.INFORMATION_MESSAGE);
                onDone.accept(message + " Give back " + Theme.peso(refund.getTotal()) + ".");
                reasonBox.setSelectedItem("");
                reloadOrders();
                return;
            } catch (InvalidManagerCodeException ex) {
                if (attempt == MAX_TRIES) {
                    Theme.error(this, "Wrong manager code " + MAX_TRIES + " times. The refund request was cancelled.");
                    closeWindow();
                    return;
                }
                Theme.error(this, ex.getMessage() + " You have " + (MAX_TRIES - attempt) + " more "
                        + (MAX_TRIES - attempt == 1 ? "try." : "tries."));
            } catch (IllegalArgumentException | IllegalStateException ex) {
                Theme.error(this, ex.getMessage());
                return;
            }
        }
    }

    // ask the manager to type the manager code (the numbers are hidden)
    // it gives null if the manager cancels
    private String askManagerCode(int attempt) {
        JPasswordField codeField = new JPasswordField(12);
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.add(new JLabel("Manager approval code for the refund of " + amountLabel.getText() + ":"),
                BorderLayout.NORTH);
        panel.add(codeField, BorderLayout.CENTER);
        // the cursor goes in the code box when the box opens
        JOptionPane pane = new JOptionPane(panel, JOptionPane.QUESTION_MESSAGE, JOptionPane.OK_CANCEL_OPTION);
        JDialog dialog = pane.createDialog(this, "Manager Approval (try " + attempt + " of " + MAX_TRIES + ")");
        dialog.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowOpened(java.awt.event.WindowEvent e) {
                codeField.requestFocusInWindow();
            }
        });
        dialog.setVisible(true);
        Object result = pane.getValue();
        String code = new String(codeField.getPassword());
        codeField.setText(""); // do not keep the code in the box
        return result instanceof Integer && (Integer) result == JOptionPane.OK_OPTION ? code : null;
    }
}
