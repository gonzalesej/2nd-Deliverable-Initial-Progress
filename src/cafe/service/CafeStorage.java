package cafe.service;

import cafe.model.ActionLog;
import cafe.model.AppSettings;
import cafe.model.Category;
import cafe.model.MenuItem;
import cafe.model.Order;
import cafe.model.OrderLine;
import cafe.model.OrderStatus;
import cafe.model.Refund;
import cafe.model.Role;
import cafe.model.User;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

    // ---------- refunds and manager codes (saved in the database) ----------

    // make the refunds table and the manager codes table if they are not there yet
    // (it is safe to run this many times)
    private static void createRefundTablesIfMissing(Connection c) throws SQLException {
        try (Statement st = c.createStatement()) {
            // one row for each item of a refund (a refund with 2 items has 2 rows with the same refund_id)
            st.executeUpdate("CREATE TABLE IF NOT EXISTS refunds ("
                    + "refund_id INT NOT NULL, "
                    + "order_id INT NOT NULL, "
                    + "order_created_at DATETIME NOT NULL, "
                    + "item_name VARCHAR(150) NOT NULL, "
                    + "quantity INT NOT NULL, "
                    + "amount DECIMAL(10,2) NOT NULL, "
                    + "reason VARCHAR(255) NOT NULL, "
                    + "requested_by VARCHAR(100) NOT NULL, "
                    + "approved_by VARCHAR(100) NOT NULL, "
                    + "refunded_at DATETIME NOT NULL, "
                    + "PRIMARY KEY (refund_id, item_name))");
            // the manager codes are saved as hashes, never as the real code
            st.executeUpdate("CREATE TABLE IF NOT EXISTS manager_codes ("
                    + "user_id VARCHAR(50) NOT NULL PRIMARY KEY, "
                    + "code_hash VARCHAR(255) NOT NULL)");
        }
    }

    // save one refund to the database (all its rows are saved together, or none)
    // it throws an error if the database could not save it
    void saveRefund(Refund refund) {
        String sql = "INSERT INTO refunds (refund_id, order_id, order_created_at, item_name, quantity, amount, "
                + "reason, requested_by, approved_by, refunded_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = Database.connect()) {
            createRefundTablesIfMissing(c);
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                for (Refund.Line line : refund.getLines()) {
                    ps.setInt(1, refund.getId());
                    ps.setInt(2, refund.getOrderId());
                    ps.setTimestamp(3, Timestamp.valueOf(refund.getOrderCreatedAt().withNano(0)));
                    ps.setString(4, line.getItemName());
                    ps.setInt(5, line.getQuantity());
                    ps.setBigDecimal(6, java.math.BigDecimal.valueOf(line.getAmount())
                            .setScale(2, java.math.RoundingMode.HALF_UP));
                    ps.setString(7, refund.getReason());
                    ps.setString(8, refund.getRequestedBy());
                    ps.setString(9, refund.getApprovedBy());
                    ps.setTimestamp(10, Timestamp.valueOf(refund.getRefundedAt().withNano(0)));
                    ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        } catch (Exception e) {
            System.out.println("Could not save refund: " + e.getMessage());
            throw new IllegalStateException("Could not save the refund to the database: " + e.getMessage(), e);
        }
    }

    // read all the refunds from the database (the rows with the same refund_id become one refund)
    List<Refund> loadRefunds() {
        Map<Integer, List<Refund.Line>> lines = new LinkedHashMap<>();
        Map<Integer, Object[]> heads = new HashMap<>();
        try (Connection c = Database.connect()) {
            createRefundTablesIfMissing(c);
            try (PreparedStatement ps = c.prepareStatement("SELECT * FROM refunds ORDER BY refund_id, item_name");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("refund_id");
                    lines.computeIfAbsent(id, k -> new ArrayList<>()).add(new Refund.Line(
                            rs.getString("item_name"), rs.getInt("quantity"), rs.getBigDecimal("amount").doubleValue()));
                    heads.putIfAbsent(id, new Object[]{rs.getInt("order_id"),
                            rs.getTimestamp("order_created_at").toLocalDateTime(), rs.getString("reason"),
                            rs.getString("requested_by"), rs.getString("approved_by"),
                            rs.getTimestamp("refunded_at").toLocalDateTime()});
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Could not load refunds", e);
        }
        List<Refund> out = new ArrayList<>();
        for (Map.Entry<Integer, List<Refund.Line>> entry : lines.entrySet()) {
            Object[] h = heads.get(entry.getKey());
            out.add(new Refund(entry.getKey(), (Integer) h[0], (LocalDateTime) h[1], entry.getValue(),
                    (String) h[2], (String) h[3], (String) h[4], (LocalDateTime) h[5]));
        }
        return out;
    }

    // read the manager codes (user id and hash) from the database
    Map<String, String> loadManagerCodes() {
        Map<String, String> out = new HashMap<>();
        try (Connection c = Database.connect()) {
            createRefundTablesIfMissing(c);
            try (PreparedStatement ps = c.prepareStatement("SELECT user_id, code_hash FROM manager_codes");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.put(rs.getString("user_id"), rs.getString("code_hash"));
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Could not load manager codes", e);
        }
        return out;
    }

    // save (or replace) the manager code of one manager
    // it throws an error if the database could not save it
    void saveManagerCode(String userId, String codeHash) {
        try (Connection c = Database.connect()) {
            createRefundTablesIfMissing(c);
            try (PreparedStatement ps = c.prepareStatement("REPLACE INTO manager_codes (user_id, code_hash) VALUES (?, ?)")) {
                ps.setString(1, userId);
                ps.setString(2, codeHash);
                ps.executeUpdate();
            }
        } catch (Exception e) {
            System.out.println("Could not save manager code: " + e.getMessage());
            throw new IllegalStateException("Could not save the manager code to the database: " + e.getMessage(), e);
        }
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