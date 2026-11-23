package cafe.ui;

import cafe.model.AppSettings;
import cafe.service.CafeService;

import javax.swing.*;
import java.awt.*;

// This class is the Settings tab for the admin.
// It lets the admin change the cafe profile and the tax rate used for new orders.
class SettingsPanel extends JPanel implements Refreshable {
    // the service we use to get and change the data
    private final CafeService service;
    // the boxes where the admin types the cafe name, the address, and the tax rate
    private final JTextField nameField = new JTextField(30);
    private final JTextField addressField = new JTextField(30);
    private final JTextField taxField = new JTextField(8);
    // the label that shows the message after saving
    private final JLabel statusLabel = new JLabel(" ");

    // make the whole settings screen
    SettingsPanel(CafeService service) {
        super(new BorderLayout(10, 10));
        this.service = service;
        setBorder(Theme.pad(12));
        add(Theme.sectionTitle("SYSTEM SETTINGS"), BorderLayout.NORTH);

        // the box for the cafe name and the address
        JPanel profile = new JPanel(new GridBagLayout());
        profile.setBorder(Theme.titled("Cafe Profile"));
        addRow(profile, 0, "Cafe Name:", nameField);
        addRow(profile, 1, "Address:", addressField);

        // the box for the tax rate
        JPanel defaults = new JPanel(new GridBagLayout());
        defaults.setBorder(Theme.titled("Menu Defaults"));
        addRow(defaults, 0, "Default Tax Rate (%):", taxField);

        // the update button and the message beside it
        JButton update = new JButton("UPDATE SETTINGS");
        update.addActionListener(e -> save());
        statusLabel.setForeground(Theme.GREEN);
        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttonRow.add(update);
        buttonRow.add(statusLabel);

        // put the three parts in one column
        JPanel stack = new JPanel();
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        // align all of them to the left
        for (JComponent part : new JComponent[]{profile, defaults, buttonRow}) {
            part.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        stack.add(profile);
        stack.add(Box.createVerticalStrut(12));
        stack.add(defaults);
        stack.add(Box.createVerticalStrut(12));
        stack.add(buttonRow);

        // the holder keeps the column at its normal size, at the top left
        JPanel holder = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        holder.add(stack);
        add(holder, BorderLayout.CENTER);

        refresh();
    }

    // add one row to a panel: the label on the left and the box on the right
    private static void addRow(JPanel panel, int row, String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = row;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(6, 8, 6, 12);
        panel.add(new JLabel(label), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        panel.add(field, c);
    }

    // put the saved settings in the boxes
    @Override
    public void refresh() {
        AppSettings settings = service.getSettings();
        nameField.setText(settings.getCafeName());
        addressField.setText(settings.getAddress());
        taxField.setText(String.valueOf(settings.getTaxRate()));
        statusLabel.setText(" ");
    }

    // save the new settings
    // if something is wrong, show an error message
    private void save() {
        try {
            double tax;
            // change the tax text into a number
            try {
                tax = Double.parseDouble(taxField.getText().trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Tax rate must be a number, for example 12.");
            }
            service.updateSettings(nameField.getText(), addressField.getText(), tax);
            statusLabel.setText("Settings saved.");
        } catch (IllegalArgumentException ex) {
            statusLabel.setText(" ");
            Theme.error(this, ex.getMessage());
        }
    }
}