package cafe.ui;

import cafe.model.Category;
import cafe.model.MenuItem;
import cafe.service.CafeService;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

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
            long start = System.nanoTime();
            refresh();
            ExecTime.show(this, "Menu filter", start);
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
        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 8));
        fields.add(new JLabel("Item name:"));
        fields.add(nameField);
        fields.add(new JLabel("Category:"));
        fields.add(categoryBox);
        fields.add(new JLabel("Price:"));
        fields.add(priceField);

        // ----- the picture (optional) -----
        // keptPath[0] is the picture the item already has (null if none)
        // newFile[0] is a picture the manager just chose (it is copied only when they press Add/Save)
        String[] keptPath = {existing == null ? null : existing.getImagePath()};
        File[] newFile = {null};

        // a small box that shows the picture
        JLabel preview = new JLabel("", SwingConstants.CENTER);
        preview.setPreferredSize(new Dimension(160, 110));
        preview.setBorder(BorderFactory.createLineBorder(Theme.LIGHT_BROWN));
        Runnable showPreview = () -> {
            String path = newFile[0] != null ? newFile[0].getPath() : keptPath[0];
            BufferedImage picture = MenuCard.loadPicture(path);
            if (picture == null) {
                preview.setIcon(null);
                preview.setText("No picture");
            } else {
                // make the picture smaller so it fits in the box (without stretching it)
                double scale = Math.min(156.0 / picture.getWidth(), 106.0 / picture.getHeight());
                int w = Math.max(1, (int) (picture.getWidth() * scale));
                int h = Math.max(1, (int) (picture.getHeight() * scale));
                preview.setIcon(new ImageIcon(picture.getScaledInstance(w, h, Image.SCALE_SMOOTH)));
                preview.setText("");
            }
        };
        showPreview.run();

        // the button to choose a picture from the computer
        JButton chooseButton = new JButton("Choose Picture...");
        chooseButton.setFocusPainted(false);
        chooseButton.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Choose a picture for this item");
            chooser.setAcceptAllFileFilterUsed(false);
            chooser.setFileFilter(new FileNameExtensionFilter("Pictures (JPG, PNG, GIF)", "jpg", "jpeg", "png", "gif"));
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                File file = chooser.getSelectedFile();
                if (MenuCard.loadPicture(file.getPath()) == null) {
                    Theme.error(this, "That file is not a picture we can open. Please choose a JPG, PNG, or GIF.");
                } else {
                    newFile[0] = file;
                    showPreview.run();
                }
            }
        });

        // the button to take the picture away (the card shows the letters again)
        JButton removeButton = new JButton("Remove Picture");
        removeButton.setFocusPainted(false);
        removeButton.addActionListener(e -> {
            newFile[0] = null;
            keptPath[0] = null;
            showPreview.run();
        });

        // the two buttons under each other, next to the preview
        JPanel pictureButtons = new JPanel(new GridLayout(0, 1, 0, 6));
        pictureButtons.add(chooseButton);
        pictureButtons.add(removeButton);
        JPanel pictureButtonsTop = new JPanel(new BorderLayout());
        pictureButtonsTop.add(pictureButtons, BorderLayout.NORTH);

        JPanel pictureRow = new JPanel(new BorderLayout(8, 0));
        pictureRow.add(new JLabel("Picture (optional):"), BorderLayout.NORTH);
        pictureRow.add(preview, BorderLayout.WEST);
        pictureRow.add(pictureButtonsTop, BorderLayout.CENTER);

        // the text boxes on top, the picture below
        JPanel form = new JPanel(new BorderLayout(0, 12));
        form.add(fields, BorderLayout.NORTH);
        form.add(pictureRow, BorderLayout.CENTER);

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
                    // if a new picture was chosen, copy it into the app's images folder now
                    if (newFile[0] != null) {
                        keptPath[0] = service.saveMenuPicture(newFile[0]);
                        newFile[0] = null;
                    }
                    if (existing == null) {
                        service.addMenuItem(nameField.getText(), category, price, keptPath[0]);
                    } else {
                        service.updateMenuItem(existing, nameField.getText(), category, price, keptPath[0]);
                    }
                    break;
                } catch (RuntimeException ex) {
                    // show any problem (wrong price, picture could not be copied, database error)
                    // and keep the form open so nothing typed is lost
                    System.out.println("Could not save menu item: " + ex);
                    Theme.error(this, ex.getMessage());
                    refresh(); // show what is in memory now
                }
            } else if (existing != null && choice == 1) {
                // the second button when editing: Delete (ask first)
                if (Theme.confirm(this, "Delete \"" + existing.getName() + "\" from the menu?")) {
                    try {
                        service.deleteMenuItem(existing);
                    } catch (RuntimeException ex) {
                        Theme.error(this, ex.getMessage());
                    }
                    break;
                }
            } else {
                break; // Cancel, or the dialog was closed
            }
        }
        refresh();
    }
}