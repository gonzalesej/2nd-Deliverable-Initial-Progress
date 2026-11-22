package cafe.ui;

import cafe.model.User;
import cafe.service.CafeService;

import javax.swing.*;
import java.awt.*;

// This class is the login window, the first screen of the app.
// The user types a username and a password to sign in.
public class LoginFrame extends JFrame {
    // the service we use to check the login
    private final CafeService service;
    // the box where the user types the username
    private final JTextField usernameField = new JTextField(18);
    // the box where the user types the password (the letters are hidden)
    private final JPasswordField passwordField = new JPasswordField(18);
    // the label that shows the error message
    private final JLabel messageLabel = new JLabel(" ", SwingConstants.CENTER);

    // make the login window
    public LoginFrame(CafeService service) {
        super("Cafe POS - Login");
        this.service = service;
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        // brown banner with the name of the system
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBackground(Theme.BROWN);
        header.setBorder(BorderFactory.createEmptyBorder(20, 28, 20, 28));
        JLabel title = new JLabel("CAFE POS");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 28f));
        JLabel cafeName = new JLabel(service.getSettings().getCafeName());
        cafeName.setFont(cafeName.getFont().deriveFont(Font.BOLD, 15f));
        JLabel subtitle = new JLabel("Cafe Menu Ordering and Transaction Management System");
        // make the labels white and put them in the center
        for (JLabel label : new JLabel[]{title, cafeName, subtitle}) {
            label.setForeground(Color.WHITE);
            label.setAlignmentX(Component.CENTER_ALIGNMENT);
        }
        header.add(title);
        header.add(Box.createVerticalStrut(4));
        header.add(cafeName);
        header.add(Box.createVerticalStrut(2));
        header.add(subtitle);

        // sign-in form
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(22, 36, 14, 36));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.WEST;

        // first row: username
        c.gridx = 0;
        c.gridy = 0;
        form.add(new JLabel("Username:"), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        form.add(usernameField, c);

        // second row: password
        c.gridx = 0;
        c.gridy = 1;
        c.fill = GridBagConstraints.NONE;
        c.weightx = 0;
        form.add(new JLabel("Password:"), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        form.add(passwordField, c);

        // third row: the login button
        JButton loginButton = new JButton("LOG IN");
        loginButton.addActionListener(e -> attemptLogin());
        c.gridx = 0;
        c.gridy = 2;
        c.gridwidth = 2;
        c.insets = new Insets(14, 6, 6, 6);
        form.add(loginButton, c);

        // fourth row: the error message (red text)
        messageLabel.setForeground(Theme.RED);
        c.gridy = 3;
        c.insets = new Insets(6, 6, 6, 6);
        form.add(messageLabel, c);

        // banner on top, form in the middle
        setLayout(new BorderLayout());
        add(header, BorderLayout.NORTH);
        add(form, BorderLayout.CENTER);
        getRootPane().setDefaultButton(loginButton); // pressing Enter logs in

        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    // check the username and password
    // if it is correct, open the dashboard, if not, show the error message
    private void attemptLogin() {
        try {
            User user = service.login(usernameField.getText(), new String(passwordField.getPassword()));
            new DashboardFrame(service, user).setVisible(true);
            dispose();
        } catch (IllegalArgumentException ex) {
            // show the error, clear the password, and put the cursor back in the password box
            messageLabel.setText(ex.getMessage());
            passwordField.setText("");
            passwordField.requestFocusInWindow();
        }
    }
}