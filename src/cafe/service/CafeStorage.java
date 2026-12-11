package cafe.service;

import cafe.model.ActionLog;
import cafe.model.AppSettings;
import cafe.model.Category;
import cafe.model.MenuItem;
import cafe.model.Order;
import cafe.model.OrderLine;
import cafe.model.OrderStatus;
import cafe.model.Role;
import cafe.model.User;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// This class saves and loads the data of the cafe app.
// It changes the objects into rows of text and writes them to files, and it reads them back.
final class CafeStorage {
    // this does the real reading and writing of the files
    private final DataStore store;

    // make the storage and use the folder given
    CafeStorage(Path dir) {
        this.store = new DataStore(dir);
    }

    // check if the app already saved data before (users.txt exists)
    boolean hasData() {
        return store.exists("users.txt");
    }

    // ---------- users ----------

    // save all the users to the database
    void saveUsers(List<User> users) {
        String sql = "REPLACE INTO users VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (User u : users) {
                ps.setString(1, u.getUserId());
                ps.setString(2, u.getUsername());
                ps.setString(3, u.getPasswordHash());
                ps.setString(4, u.getFullName());
                ps.setString(5, u.getRole().name());
                ps.setBoolean(6, u.isEnabled());
                ps.executeUpdate();
            }
        } catch (Exception e) {
            System.out.println("Could not save users: " + e.getMessage());
        }
    }

    // read the users from the database
    List<User> loadUsers() {
        List<User> out = new ArrayList<>();
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM users");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(new User(rs.getString("user_id"), rs.getString("username"),
                        rs.getString("password_hash"), rs.getString("full_name"),
                        Role.valueOf(rs.getString("role")), rs.getBoolean("enabled")));
            }
        } catch (Exception e) {
            // stop here, so the saved accounts are not overwritten
            throw new RuntimeException("Could not load users", e);
        }
        return out;
    }

    // ---------- menu ----------

    // save all the menu items to the database
    void saveMenu(List<MenuItem> menu) {
        String sql = "INSERT INTO menu_items (id, name, category, price, image_path) VALUES (?, ?, ?, ?, ?)";
        try (Connection c = Database.connect()) {
            // make sure the table has the picture column (only adds it the first time)
            addImageColumnIfMissing(c);
            // save everything together, so nothing is lost if it fails
            c.setAutoCommit(false);
            // clear the table first, so deleted items are removed too
            c.prepareStatement("DELETE FROM menu_items").executeUpdate();
            PreparedStatement ps = c.prepareStatement(sql);
            for (MenuItem m : menu) {
                ps.setInt(1, m.getId());
                ps.setString(2, m.getName());
                ps.setString(3, m.getCategory().name());
                ps.setDouble(4, m.getPrice());
                ps.setString(5, m.getImagePath()); // null when there is no picture
                ps.executeUpdate();
            }
            c.commit();
        } catch (Exception e) {
            System.out.println("Could not save menu: " + e.getMessage());
            // tell the screen too, so the manager knows the change was not saved in the database
            throw new IllegalStateException("Could not save the menu to the database: " + e.getMessage(), e);
        }
    }

    // read the menu items from the database
    List<MenuItem> loadMenu() {
        List<MenuItem> out = new ArrayList<>();
        try (Connection c = Database.connect()) {
            // make sure the table has the picture column (only adds it the first time)
            addImageColumnIfMissing(c);
            try (PreparedStatement ps = c.prepareStatement("SELECT * FROM menu_items ORDER BY id");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MenuItem item = new MenuItem(rs.getInt("id"), rs.getString("name"),
                            Category.valueOf(rs.getString("category")), rs.getDouble("price"));
                    item.setImagePath(rs.getString("image_path"));
                    out.add(item);
                }
            }
        } catch (Exception e) {
            // stop here, so the saved menu is not overwritten
            throw new RuntimeException("Could not load menu", e);
        }
        return out;
    }

    // add the "image_path" column to the menu_items table if it is not there yet
    // (old databases were made before pictures existed, so we add it for them automatically)
    private static void addImageColumnIfMissing(Connection c) throws SQLException {
        // try to read the column, if it works the column is already there
        try (Statement st = c.createStatement()) {
            st.executeQuery("SELECT image_path FROM menu_items LIMIT 1").close();
            return;
        } catch (SQLException missing) {
            // the column is not there yet, so we add it below
        }
        try (Statement st = c.createStatement()) {
            st.executeUpdate("ALTER TABLE menu_items ADD COLUMN image_path VARCHAR(255) NULL");
        }
    }

    // ---------- orders (an "O" row for the order, then one "L" row per item line) ----------

    // save all the orders to orders.txt
    // each order gets an "O" row and then an "L" row for each item in it
    void saveOrders(List<Order> orders) {
        List<String[]> rows = new ArrayList<>();
        for (Order o : orders) {
            rows.add(new String[]{"O", String.valueOf(o.getId()), o.getCustomerName(), o.getStaffName(),
                    String.valueOf(o.getTaxRate()), o.getStatus().name(), o.getCreatedAt().toString(),
                    o.getCompletedAt() == null ? "" : o.getCompletedAt().toString()});
            for (OrderLine l : o.getLines()) {
                rows.add(new String[]{"L", String.valueOf(o.getId()), l.getItemName(),
                        String.valueOf(l.getQuantity()), String.valueOf(l.getUnitPrice())});
            }
        }
        save("orders.txt", rows);
    }

    // read the orders from orders.txt
    // an "L" row belongs to the "O" row before it
    List<Order> loadOrders() {
        List<Order> out = new ArrayList<>();
        Order current = null;
        for (String[] r : load("orders.txt")) {
            try {
                if (r[0].equals("O")) {
                    // an empty text means the order is not completed yet
                    LocalDateTime completed = r[7].isEmpty() ? null : LocalDateTime.parse(r[7]);
                    current = new Order(Integer.parseInt(r[1]), r[2], r[3], Double.parseDouble(r[4]),
                            new ArrayList<>(), LocalDateTime.parse(r[6]), OrderStatus.valueOf(r[5]), completed);
                    out.add(current);
                } else if (r[0].equals("L") && current != null) {
                    current.getLines().add(new OrderLine(r[2], Double.parseDouble(r[4]), Integer.parseInt(r[3])));
                }
            } catch (RuntimeException e) {
                // skip a damaged line
            }
        }
        return out;
    }

    // ---------- settings ----------

    // save the cafe settings to settings.txt
    void saveSettings(AppSettings s) {
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"cafeName", s.getCafeName()});
        rows.add(new String[]{"address", s.getAddress()});
        rows.add(new String[]{"taxRate", String.valueOf(s.getTaxRate())});
        save("settings.txt", rows);
    }

    // read the cafe settings from settings.txt
    AppSettings loadSettings() {
        AppSettings s = new AppSettings();
        for (String[] r : load("settings.txt")) {
            try {
                if (r[0].equals("cafeName")) {
                    s.setCafeName(r[1]);
                } else if (r[0].equals("address")) {
                    s.setAddress(r[1]);
                } else if (r[0].equals("taxRate")) {
                    s.setTaxRate(Double.parseDouble(r[1]));
                }
            } catch (RuntimeException e) {
                // keep the default for a damaged line
            }
        }
        return s;
    }

    // ---------- system logs ----------

    // save all the logs to logs.txt
    void saveLogs(List<ActionLog> logs) {
        List<String[]> rows = new ArrayList<>();
        for (ActionLog l : logs) {
            rows.add(logRow(l));
        }
        save("logs.txt", rows);
    }

    // add one log at the end of logs.txt
    void appendLog(ActionLog log) {
        try {
            store.append("logs.txt", logRow(log));
        } catch (IOException e) {
            System.err.println("Could not save logs.txt: " + e.getMessage());
        }
    }

    // read the logs from logs.txt
    List<ActionLog> loadLogs() {
        List<ActionLog> out = new ArrayList<>();
        for (String[] r : load("logs.txt")) {
            try {
                out.add(new ActionLog(LocalDateTime.parse(r[0]), r[1], r[2], r[3], r[4]));
            } catch (RuntimeException e) {
                // skip a damaged line
            }
        }
        return out;
    }

    // change one log into a row of text
    private static String[] logRow(ActionLog l) {
        return new String[]{l.getTimestamp().toString(), l.getUsername(), l.getRoleLabel(), l.getAction(), l.getDetails()};
    }

    // ---------- helpers ----------

    // write the rows to a file (it prints an error if it fails)
    private void save(String file, List<String[]> rows) {
        try {
            store.write(file, rows);
        } catch (IOException e) {
            System.err.println("Could not save " + file + ": " + e.getMessage());
        }
    }

    // read the rows from a file (it gives an empty list if it fails)
    private List<String[]> load(String file) {
        try {
            return store.read(file);
        } catch (IOException e) {
            System.err.println("Could not read " + file + ": " + e.getMessage());
            return new ArrayList<>();
        }
    }
}