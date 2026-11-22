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

    // save all the users to users.txt
    void saveUsers(List<User> users) {
        List<String[]> rows = new ArrayList<>();
        for (User u : users) {
            rows.add(new String[]{u.getUserId(), u.getUsername(), u.getPasswordHash(), u.getFullName(),
                    u.getRole().name(), String.valueOf(u.isEnabled())});
        }
        save("users.txt", rows);
    }

    // read the users from users.txt
    List<User> loadUsers() {
        List<User> out = new ArrayList<>();
        for (String[] r : load("users.txt")) {
            try {
                out.add(new User(r[0], r[1], r[2], r[3], Role.valueOf(r[4]), Boolean.parseBoolean(r[5])));
            } catch (RuntimeException e) {
                // skip a damaged line
            }
        }
        return out;
    }

    // ---------- menu ----------

    // save all the menu items to menu.txt
    void saveMenu(List<MenuItem> menu) {
        List<String[]> rows = new ArrayList<>();
        for (MenuItem m : menu) {
            rows.add(new String[]{String.valueOf(m.getId()), m.getName(), m.getCategory().name(),
                    String.valueOf(m.getPrice())});
        }
        save("menu.txt", rows);
    }

    // read the menu items from menu.txt
    List<MenuItem> loadMenu() {
        List<MenuItem> out = new ArrayList<>();
        for (String[] r : load("menu.txt")) {
            try {
                out.add(new MenuItem(Integer.parseInt(r[0]), r[1], Category.valueOf(r[2]), Double.parseDouble(r[3])));
            } catch (RuntimeException e) {
                // skip a damaged line
            }
        }
        return out;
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