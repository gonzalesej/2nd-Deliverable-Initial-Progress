package cafe.ui;

import cafe.model.Role;
import cafe.model.User;
import cafe.service.CafeService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

// This class is the User Accounts tab for the admin.
// It shows the list of accounts. The admin can create a new account, change a role or status,
// and reset a password.
class UserAccountsPanel extends JPanel implements Refreshable {
    // the service we use to get and change the data
    private final CafeService service;
    // all the roles (admin, manager, staff)
    private final Role[] roles = Role.values();

    // the box where the admin types the search text
    private final JTextField searchField = new JTextField(22);
    // the table of the users
    private final DefaultTableModel model =
            Theme.readOnlyModel("User ID", "Full Name", "Username", "Assigned Role", "Status", "Action");
    private final JTable table = Theme.createTable(model);
    // the users in the same order as the rows of the table
    private final List<User> shown = new ArrayList<>();

    // edit form
    private final JPanel formBox = new JPanel(new BorderLayout(0, 8));
    private final JTextField nameField = new JTextField(18);
    // one radio button for each role
    private final JRadioButton[] roleButtons = new JRadioButton[roles.length];
    private final ButtonGroup roleGroup = new ButtonGroup();
    private final JRadioButton enabledRadio = new JRadioButton("Enabled");
    private final JRadioButton disabledRadio = new JRadioButton("Disabled");
    private final ButtonGroup statusGroup = new ButtonGroup();
    // the checkboxes that show what the role can do
    private final JCheckBox[] permissionBoxes = {
            new JCheckBox("Record Orders"),
            new JCheckBox("Process Queue (Dequeue)"),
            new JCheckBox("Manage Menu Items"),
            new JCheckBox("View Sales Reports"),
            new JCheckBox("Manage Users & Settings")
    };
    private final JButton saveButton = new JButton("SAVE CHANGES");
    private final JButton cancelButton = new JButton("CANCEL");
    private final JButton resetButton = new JButton("RESET PASSWORD");
    // the user we are editing now (null if nothing is selected)
    private User editing;

    // make the whole user accounts screen
    UserAccountsPanel(CafeService service) {
        super(new BorderLayout(10, 10));
        this.service = service;
        setBorder(Theme.pad(12));

        // top bar: search + create
        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchRow.add(Theme.sectionTitle("SYSTEM USER MANAGEMENT"));
        searchRow.add(Box.createHorizontalStrut(20));
        searchRow.add(new JLabel("Search user:"));
        searchRow.add(searchField);
        JButton createButton = new JButton("+ CREATE NEW ACCOUNT");
        createButton.addActionListener(e -> createAccount());
        JPanel top = new JPanel(new BorderLayout());
        top.add(searchRow, BorderLayout.WEST);
        top.add(createButton, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        // user table
        Theme.setColumnWidths(table, 80, 200, 140, 140, 90, 70);
        add(new JScrollPane(table), BorderLayout.CENTER);

        // the edit form at the bottom
        add(buildForm(), BorderLayout.SOUTH);

        // search again every time the text changes
        Theme.onChange(searchField, this::refresh);
        // when the user clicks a row, put that user in the form
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelected();
            }
        });
        refresh();
    }

    // make the edit form with the name, the status, the role, the permissions, and the buttons
    private JPanel buildForm() {
        formBox.setBorder(Theme.titled("Edit User Role & Permissions"));

        // left column: full name and status
        JPanel statusRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        statusGroup.add(enabledRadio);
        statusGroup.add(disabledRadio);
        statusRow.add(enabledRadio);
        statusRow.add(disabledRadio);
        JPanel left = new JPanel(new GridLayout(0, 1, 0, 4));
        left.add(new JLabel("Full Name"));
        left.add(nameField);
        left.add(new JLabel("Status"));
        left.add(statusRow);

        // middle column: role
        JPanel middle = new JPanel(new GridLayout(0, 1, 0, 4));
        middle.add(new JLabel("Role"));
        for (int i = 0; i < roles.length; i++) {
            roleButtons[i] = new JRadioButton(roles[i].getLabel());
            // update the permission checkboxes when a role is clicked
            roleButtons[i].addActionListener(e -> updatePermissionPreview());
            roleGroup.add(roleButtons[i]);
            middle.add(roleButtons[i]);
        }

        // right column: what the role allows (shown only, decided by the role)
        JPanel right = new JPanel(new GridLayout(0, 1, 0, 0));
        right.add(new JLabel("Access Permissions (set by role)"));
        for (JCheckBox box : permissionBoxes) {
            box.setEnabled(false);
            right.add(box);
        }

        // put the three columns side by side
        JPanel columns = new JPanel(new GridLayout(1, 3, 20, 0));
        columns.add(left);
        columns.add(middle);
        columns.add(right);

        // the buttons at the bottom of the form
        cancelButton.addActionListener(e -> loadSelected()); // puts back what is saved
        saveButton.addActionListener(e -> saveChanges());
        resetButton.addActionListener(e -> resetPassword());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(resetButton);
        buttons.add(cancelButton);
        buttons.add(saveButton);

        formBox.add(columns, BorderLayout.CENTER);
        formBox.add(buttons, BorderLayout.SOUTH);
        return formBox;
    }

    // reload the users and show only the ones that match the search text
    @Override
    public void refresh() {
        String query = searchField.getText().trim().toLowerCase();
        // remember the user we are editing so we can select it again
        String keepId = editing == null ? null : editing.getUserId();

        shown.clear();
        model.setRowCount(0);
        for (User user : service.getUsers()) {
            // join all the text of the user so we can search in it
            String haystack = (user.getUserId() + " " + user.getFullName() + " " + user.getUsername() + " "
                    + user.getRole().getLabel()).toLowerCase();
            // skip the users that do not match the search
            if (!query.isEmpty() && !haystack.contains(query)) {
                continue;
            }
            shown.add(user);
            model.addRow(new Object[]{user.getUserId(), user.getFullName(), user.getUsername(),
                    user.getRole().getLabel(), user.isEnabled() ? "Enabled" : "Disabled", "EDIT"});
        }
        // select the same user again if it is still in the table
        if (keepId != null) {
            for (int i = 0; i < shown.size(); i++) {
                if (shown.get(i).getUserId().equals(keepId)) {
                    table.setRowSelectionInterval(i, i);
                    break;
                }
            }
        }
        // if nothing is selected, clear the form
        if (table.getSelectedRow() < 0) {
            loadSelected();
        }
    }

    // fill the edit form with the selected user (or clear it when nothing is selected)
    private void loadSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= shown.size()) {
            // nothing is selected, so clear and turn off the form
            editing = null;
            nameField.setText("");
            roleGroup.clearSelection();
            statusGroup.clearSelection();
            formBox.setBorder(Theme.titled("Edit User Role & Permissions  (select a user above)"));
            setFormEnabled(false);
        } else {
            // put the info of the selected user in the form
            editing = shown.get(row);
            nameField.setText(editing.getFullName());
            for (int i = 0; i < roles.length; i++) {
                roleButtons[i].setSelected(roles[i] == editing.getRole());
            }
            enabledRadio.setSelected(editing.isEnabled());
            disabledRadio.setSelected(!editing.isEnabled());
            formBox.setBorder(Theme.titled("Edit User Role & Permissions  (" + editing.getUserId() + ")"));
            setFormEnabled(true);
        }
        updatePermissionPreview();
    }

    // turn the form on or off
    private void setFormEnabled(boolean on) {
        nameField.setEnabled(on);
        for (JRadioButton button : roleButtons) {
            button.setEnabled(on);
        }
        enabledRadio.setEnabled(on);
        disabledRadio.setEnabled(on);
        saveButton.setEnabled(on);
        cancelButton.setEnabled(on);
        resetButton.setEnabled(on);
    }

    // get the role that is selected in the form (null if none)
    private Role selectedRole() {
        for (int i = 0; i < roles.length; i++) {
            if (roleButtons[i].isSelected()) {
                return roles[i];
            }
        }
        return null;
    }

    // check the permission boxes that match the selected role
    private void updatePermissionPreview() {
        Role role = editing == null ? null : selectedRole();
        boolean[] allowed = permissionsFor(role);
        for (int i = 0; i < permissionBoxes.length; i++) {
            permissionBoxes[i].setSelected(allowed[i]);
        }
    }

    // get what a role can do
    // the order is the same as the checkboxes: record, queue, menu, reports, users/settings
    private static boolean[] permissionsFor(Role role) {
        if (role == Role.ADMIN) {
            return new boolean[]{false, false, false, false, true};
        }
        if (role == Role.MANAGER) {
            return new boolean[]{false, false, true, true, false};
        }
        if (role == Role.STAFF) {
            return new boolean[]{true, true, false, false, false};
        }
        return new boolean[5];
    }

    // save the changes of the user in the form
    // if something is wrong, show an error message
    private void saveChanges() {
        if (editing == null) {
            return;
        }
        try {
            service.updateUser(editing, nameField.getText(), selectedRole(), enabledRadio.isSelected());
            refresh();
        } catch (IllegalArgumentException ex) {
            Theme.error(this, ex.getMessage());
        }
    }

    // ask for a new password and save it for the selected user
    private void resetPassword() {
        if (editing == null) {
            return;
        }
        JPasswordField passwordField = new JPasswordField(16);
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        form.add(new JLabel("New password for " + editing.getUsername() + " (at least 4 characters):"));
        form.add(passwordField);
        // keep asking until the password is okay or the user cancels
        while (true) {
            int result = JOptionPane.showConfirmDialog(this, form, "Reset Password",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) {
                return;
            }
            try {
                service.resetPassword(editing, new String(passwordField.getPassword()));
                Theme.info(this, "Password updated for " + editing.getUsername() + ".");
                return;
            } catch (IllegalArgumentException ex) {
                Theme.error(this, ex.getMessage());
            }
        }
    }

    // show a form to make a new account
    private void createAccount() {
        // the boxes of the form
        JTextField fullName = new JTextField(16);
        JTextField username = new JTextField(16);
        JPasswordField password = new JPasswordField(16);
        JComboBox<Role> role = new JComboBox<>(roles);
        role.setSelectedItem(Role.STAFF);

        // put the labels and the boxes in two columns
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Full name:"));
        form.add(fullName);
        form.add(new JLabel("Username:"));
        form.add(username);
        form.add(new JLabel("Password:"));
        form.add(password);
        form.add(new JLabel("Role:"));
        form.add(role);

        // keep showing the form until the account is made or the user cancels
        while (true) {
            int result = JOptionPane.showConfirmDialog(this, form, "Create New Account",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) {
                return;
            }
            try {
                service.addUser(fullName.getText(), username.getText(),
                        new String(password.getPassword()), (Role) role.getSelectedItem());
                // clear the search so the new user can be seen
                searchField.setText("");
                refresh();
                return;
            } catch (IllegalArgumentException ex) {
                Theme.error(this, ex.getMessage()); // keep the form open so nothing typed is lost
            }
        }
    }
}