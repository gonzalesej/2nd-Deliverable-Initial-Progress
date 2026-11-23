package cafe.ui;

import cafe.model.Category;
import cafe.model.MenuItem;
import cafe.service.CafeService;

import javax.swing.*;
import java.awt.*;

// This class is the Menu Editor tab for the manager.
// It shows the menu as cards. The manager can add a new item, or click a card to edit or delete it.
class MenuEditorPanel extends JPanel implements Refreshable {
    // the service we use to get and change the data
    private final CafeService service;
    // the grid that holds the menu cards (4 in a row)
    private final JPanel menuGrid = new JPanel(new GridLayout(0, 4, 10, 10));
    private Category categoryFilter = null; // null = show all

    // make the whole menu editor screen
    MenuEditorPanel(CafeService service) {
        super(new BorderLayout(10, 10));
        this.service = service;
        setBorder(Theme.pad(12));

        // filter buttons: ALL and one for each category
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        filters.add(Theme.sectionTitle("MENU EDITOR"));
        filters.add(Box.createHorizontalStrut(20));
        ButtonGroup group = new ButtonGroup();
        addFilter(filters, group, "ALL", null).setSelected(true);
        for (Category category : Category.values()) {
            addFilter(filters, group, category.getLabel().toUpperCase(), category);
        }

        // the add button, null means we are adding a new item
        JButton addButton = new JButton("+ ADD NEW ITEM");
        addButton.addActionListener(e -> openItemDialog(null));
        // filters on the left, add button on the right
        JPanel top = new JPanel(new BorderLayout());
        top.add(filters, BorderLayout.WEST);
        top.add(addButton, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        // the cards are inside a scroll pane
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.add(menuGrid, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(wrapper);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        add(scroll, BorderLayout.CENTER);

        refresh();
    }

    // make one filter button, when it is clicked we show only that category
    private JToggleButton addFilter(JPanel row, ButtonGroup group, String text, Category category) {
        JToggleButton button = new JToggleButton(text);
        button.setFocusPainted(false);
        button.addActionListener(e -> {
            categoryFilter = category;
            refresh();
        });
        group.add(button);
        row.add(button);
        return button;
    }

    // show the menu cards again using the filter
    @Override
    public void refresh() {
        menuGrid.removeAll();
        for (MenuItem item : service.getMenu()) {
            if (categoryFilter == null || item.getCategory() == categoryFilter) {
                menuGrid.add(new MenuCard(item, "EDIT", this::openItemDialog));
            }
        }
        menuGrid.revalidate();
        menuGrid.repaint();
    }

    // open the add form (existing is null) or the edit form for an existing item
    private void openItemDialog(MenuItem existing) {
        // the boxes of the form, if we are editing we fill them with the old values
        JTextField nameField = new JTextField(existing == null ? "" : existing.getName(), 18);
        JComboBox<Category> categoryBox = new JComboBox<>(Category.values());
        JTextField priceField = new JTextField(existing == null ? "" : String.format("%.2f", existing.getPrice()), 10);
        if (existing != null) {
            categoryBox.setSelectedItem(existing.getCategory());
        }

        // put the labels and the boxes in two columns
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Item name:"));
        form.add(nameField);
        form.add(new JLabel("Category:"));
        form.add(categoryBox);
        form.add(new JLabel("Price:"));
        form.add(priceField);

        // the buttons of the dialog are different for add and edit
        Object[] options = existing == null
                ? new Object[]{"Add", "Cancel"}
                : new Object[]{"Save", "Delete", "Cancel"};
        String title = existing == null ? "Add New Item" : "Edit Item";

        // keep showing the dialog until the user is done
        while (true) {
            int choice = JOptionPane.showOptionDialog(this, form, title, JOptionPane.DEFAULT_OPTION,
                    JOptionPane.PLAIN_MESSAGE, null, options, options[0]);
            if (choice == 0) {
                // the first button: Add or Save
                try {
                    double price = Theme.parsePrice(priceField.getText());
                    Category category = (Category) categoryBox.getSelectedItem();
                    if (existing == null) {
                        service.addMenuItem(nameField.getText(), category, price);
                    } else {
                        service.updateMenuItem(existing, nameField.getText(), category, price);
                    }
                    break;
                } catch (IllegalArgumentException ex) {
                    Theme.error(this, ex.getMessage()); // keep the form open so nothing typed is lost
                }
            } else if (existing != null && choice == 1) {
                // the second button when editing: Delete (ask first)
                if (Theme.confirm(this, "Delete \"" + existing.getName() + "\" from the menu?")) {
                    service.deleteMenuItem(existing);
                    break;
                }
            } else {
                break; // Cancel, or the dialog was closed
            }
        }
        refresh();
    }
}