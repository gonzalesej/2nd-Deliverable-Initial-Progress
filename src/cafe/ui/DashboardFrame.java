package cafe.ui;

import cafe.model.Role;
import cafe.model.User;
import cafe.service.CafeService;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDateTime;

// This class is the main window after the user logs in.
// The header is the same for everyone, but the content is different for each role.
public class DashboardFrame extends JFrame {
    // the service we use to get the data
    private final CafeService service;
    // the label that shows the shift (morning, afternoon, and so on)
    private final JLabel shiftLabel = new JLabel();
    // the label that shows the clock
    private final JLabel clockLabel = new JLabel();
    // the timer that updates the clock every second
    private final javax.swing.Timer clock;

    // make the window for the user who logged in
    public DashboardFrame(CafeService service, User user) {
        super("Cafe POS - " + user.getRole().getLabel() + " Dashboard");
        this.service = service;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // header on top, content in the middle
        add(buildHeader(user), BorderLayout.NORTH);
        add(buildContent(user), BorderLayout.CENTER);

        // start the clock, it updates every 1000 milliseconds (1 second)
        clock = new javax.swing.Timer(1000, e -> tick());
        tick();
        clock.start();

        setSize(1280, 800);
        setMinimumSize(new Dimension(1100, 680));
        setLocationRelativeTo(null);
    }

    // make the brown header with the cafe name, the user, the shift, the clock, and the logout button
    private JPanel buildHeader(User user) {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.BROWN);
        header.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

        // left side: the app name and the cafe name
        JLabel brand = new JLabel("CAFE POS");
        brand.setForeground(Color.WHITE);
        brand.setFont(brand.getFont().deriveFont(Font.BOLD, 18f));
        JLabel cafeName = new JLabel("   " + service.getSettings().getCafeName());
        cafeName.setForeground(Theme.LIGHT_BROWN);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        left.setOpaque(false);
        left.add(brand);
        left.add(cafeName);

        // right side: the user, the shift, the clock, and the logout button
        JLabel who = new JLabel(user.getFullName() + " (" + user.getRole().getLabel() + ")");
        // make all the labels white
        for (JLabel label : new JLabel[]{who, shiftLabel, clockLabel}) {
            label.setForeground(Color.WHITE);
        }
        JButton logout = new JButton("Logout");
        logout.setFocusPainted(false);
        logout.addActionListener(e -> logout());
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 18, 0));
        right.setOpaque(false);
        right.add(who);
        right.add(shiftLabel);
        right.add(clockLabel);
        right.add(logout);

        header.add(left, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    // make the content in the middle, it depends on the role of the user
    private JComponent buildContent(User user) {
        // staff sees the order screen
        if (user.getRole() == Role.STAFF) {
            return new StaffOrderPanel(service);
        }
        // manager and admin see tabs
        JTabbedPane tabs = new JTabbedPane();
        if (user.getRole() == Role.MANAGER) {
            // the tabs for the manager
            tabs.addTab("Dashboard", new ManagerDashboardPanel(service));
            tabs.addTab("Sales Report", new SalesReportPanel(service));
            tabs.addTab("Transactions", new TransactionPanel(service));
            // only the roles that can open the transaction history can see the refunds
            if (user.getRole().canViewTransactionHistory()) {
                tabs.addTab("Refunds", new RefundsPanel(service));
            }
            tabs.addTab("Menu Editor", new MenuEditorPanel(service));
        } else {
            // the tabs for the admin
            tabs.addTab("User Accounts", new UserAccountsPanel(service));
            tabs.addTab("System Logs", new SystemLogsPanel(service));
            tabs.addTab("Settings", new SettingsPanel(service));
        }
        // reload a screen's data each time its tab is opened
        tabs.addChangeListener(e -> {
            Component selected = tabs.getSelectedComponent();
            if (selected instanceof Refreshable) {
                ((Refreshable) selected).refresh();
            }
        });
        return tabs;
    }

    // update the shift label and the clock label (runs every second)
    private void tick() {
        LocalDateTime now = LocalDateTime.now();
        int hour = now.getHour();
        // choose the shift name using the hour
        shiftLabel.setText(hour < 6 ? "Night Shift" : hour < 12 ? "Morning Shift"
                : hour < 18 ? "Afternoon Shift" : "Evening Shift");
        clockLabel.setText(now.format(Theme.CLOCK));
    }

    // log the user out, close this window, and go back to the login window
    private void logout() {
        clock.stop();
        service.logout();
        dispose();
        new LoginFrame(service).setVisible(true);
    }
}