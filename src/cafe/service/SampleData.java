package cafe.service;

import cafe.model.Category;
import cafe.model.MenuItem;
import cafe.model.OrderLine;
import cafe.model.OrderStatus;
import cafe.model.Role;
import cafe.model.User;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// This class makes the sample data for the app.
// It runs the first time the program starts so every screen has something to show.
// Delete the "data" folder to start over with new sample data.
final class SampleData {

    // private so no one can make an object of this class
    private SampleData() {
    }

    // fill the service with sample users, menu items, orders, and logs
    static void populate(CafeService s) {
        // ----- users -----
        User admin = s.addUser("Admin User", "admin", "admin123", Role.ADMIN);
        User manager = s.addUser("Manager User", "manager", "manager123", Role.MANAGER);
        User staff = s.addUser("Staff User", "staff", "staff123", Role.STAFF);
        User sam = s.addUser("Sam Reyes", "sam", "sam1234", Role.STAFF);
        User casey = s.addUser("Casey Dela Cruz", "casey", "casey123", Role.STAFF);
        s.updateUser(casey, casey.getFullName(), Role.STAFF, false); // a disabled account, for the demo

        // ----- menu -----
        add(s, "Espresso", Category.COFFEE, 80);
        add(s, "Americano", Category.COFFEE, 95);
        add(s, "Cappuccino", Category.COFFEE, 120);
        add(s, "Caffe Latte", Category.COFFEE, 125);
        add(s, "Caramel Macchiato", Category.COFFEE, 145);
        add(s, "Mocha", Category.COFFEE, 135);
        add(s, "Matcha Latte", Category.NON_COFFEE, 140);
        add(s, "Chocolate Drink", Category.NON_COFFEE, 110);
        add(s, "Iced Tea", Category.NON_COFFEE, 85);
        add(s, "Strawberry Smoothie", Category.NON_COFFEE, 130);
        add(s, "Butter Croissant", Category.PASTRIES, 85);
        add(s, "Blueberry Muffin", Category.PASTRIES, 90);
        add(s, "Cinnamon Roll", Category.PASTRIES, 100);
        add(s, "Cheesecake Slice", Category.PASTRIES, 140);
        add(s, "Chocolate Chip Cookie", Category.PASTRIES, 60);

        // ----- orders -----
        // ten completed today, one cancelled, one being prepared, and two waiting in the queue
        LocalDateTime now = LocalDateTime.now();
        // each row is: customer, staff, then pairs of (item name, quantity)
        Object[][] completed = {
                {"Maria Santos", staff, "Cappuccino", 2, "Butter Croissant", 1},
                {"John Reyes", sam, "Caffe Latte", 1, "Blueberry Muffin", 1},
                {"Ana Cruz", staff, "Matcha Latte", 2},
                {"Luis Garcia", sam, "Americano", 1, "Cinnamon Roll", 1, "Espresso", 1},
                {"Sofia Lim", staff, "Strawberry Smoothie", 1, "Cheesecake Slice", 1},
                {"Paolo Tan", sam, "Caramel Macchiato", 2, "Chocolate Chip Cookie", 2},
                {"Grace Uy", staff, "Iced Tea", 3},
                {"Miguel Ramos", sam, "Mocha", 1, "Butter Croissant", 2},
                {"Hannah Co", staff, "Cappuccino", 1, "Cheesecake Slice", 1},
                {"Ethan Go", sam, "Chocolate Drink", 2, "Cinnamon Roll", 2},
        };
        // space the orders 30 minutes apart
        // but if it is early in the day, make them closer so they are still "completed today"
        // (never earlier than midnight)
        LocalDateTime startOfDay = now.toLocalDate().atStartOfDay();
        long minutesToday = Duration.between(startOfDay, now).toMinutes();
        long spacing = Math.max(1, Math.min(30, minutesToday / 12));
        for (int i = 0; i < completed.length; i++) {
            Object[] row = completed[i];
            // the time this order was completed
            LocalDateTime done = now.minusMinutes((completed.length - i) * spacing);
            // do not go before midnight
            if (done.isBefore(startOfDay)) {
                done = startOfDay;
            }
            // copy the item pairs (they start at the 3rd part of the row)
            s.seedOrder((String) row[0], (User) row[1], lines(s, Arrays.copyOfRange(row, 2, row.length)),
                    done.minusMinutes(12), OrderStatus.COMPLETED, done);
        }

        // one cancelled order
        s.seedOrder("Rico Dela Cruz", sam, lines(s, "Espresso", 1),
                now.minusMinutes(70), OrderStatus.CANCELLED, null);
        // one order being prepared
        s.seedOrder("Nina Flores", staff, lines(s, "Caffe Latte", 1, "Butter Croissant", 1),
                now.minusMinutes(9), OrderStatus.PREPARING, null);
        // two orders still waiting in the queue
        s.seedOrder("Carlo Mendoza", staff, lines(s, "Iced Tea", 2, "Blueberry Muffin", 1),
                now.minusMinutes(6), OrderStatus.WAITING, null);
        s.seedOrder("Bea Navarro", sam, lines(s, "Matcha Latte", 1, "Cheesecake Slice", 1),
                now.minusMinutes(3), OrderStatus.WAITING, null);

        // ----- a few sign-ins for the System Logs screen -----
        s.seedLog(now.minusHours(6), admin, "LOGIN", "Admin User signed in");
        s.seedLog(now.minusHours(6).plusMinutes(5), manager, "LOGIN", "Manager User signed in");
        s.seedLog(now.minusMinutes(380), staff, "LOGIN", "Staff User signed in");
    }

    // add a menu item and check that it was really added
    private static void add(CafeService s, String name, Category category, double price) {
        MenuItem item = s.addMenuItem(name, category, price);
        if (item == null) {
            throw new IllegalStateException("Could not add " + name);
        }
    }

    // make the order lines from pairs of (item name, quantity)
    private static List<OrderLine> lines(CafeService s, Object... pairs) {
        List<OrderLine> out = new ArrayList<>();
        // go two by two: the name first, then the quantity
        for (int i = 0; i < pairs.length; i += 2) {
            MenuItem item = s.findMenuItem((String) pairs[i]);
            if (item == null) {
                throw new IllegalStateException("Unknown sample menu item: " + pairs[i]);
            }
            out.add(new OrderLine(item, (Integer) pairs[i + 1]));
        }
        return out;
    }
}