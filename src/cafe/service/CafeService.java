package cafe.service;

import cafe.ds.MenuSorter;
import cafe.ds.OrderHistoryStack;
import cafe.ds.OrderQueue;
import cafe.model.ActionLog;
import cafe.model.AppSettings;
import cafe.model.Category;
import cafe.model.DailySalesReport;
import cafe.model.MenuItem;
import cafe.model.Order;
import cafe.model.OrderLine;
import cafe.model.OrderStatus;
import cafe.model.Refund;
import cafe.model.Role;
import cafe.model.SalesRangeReport;
import cafe.model.User;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// This class is the main service of the cafe app.
// It handles the users, the menu, the orders, the reports, the settings, and the logs.
public class CafeService {
    // this saves and loads the data from files
    private final CafeStorage storage;

    // the list of all users
    private final List<User> users = new ArrayList<>();
    // the list of all menu items
    private final List<MenuItem> menu = new ArrayList<>();
    // the list of every order ever made
    private final List<Order> allOrders = new ArrayList<>();
    // the queue for the waiting orders
    private final OrderQueue waitingQueue = new OrderQueue();
    // the list of orders that are being prepared
    private final List<Order> preparingOrders = new ArrayList<>();
    // the stack for the completed orders (newest on top)
    private final OrderHistoryStack completedStack = new OrderHistoryStack();
    // the list of action logs
    private final List<ActionLog> logs = new ArrayList<>();
    // the list of every refund that was given (the oldest one is first)
    private final List<Refund> refunds = new ArrayList<>();
    // the manager codes (the user id of the manager and the hash of the code, never the real code)
    private final Map<String, String> managerCodes = new HashMap<>();
    // if the refunds could not be loaded from the database, this keeps the message (otherwise null)
    private String refundSetupError;
    // the id for the next refund
    private int nextRefundId = 1;
    // the cafe settings
    private AppSettings settings = new AppSettings();

    // the user who is logged in right now
    private User currentUser;
    // the id for the next order
    private int nextOrderId = 1001;
    // the id for the next menu item
    private int nextMenuId = 1;
    // the number for the next user id
    private int nextUserNumber = 1;

    // start the service, load the saved data if there is any
    // if there is no data yet, we make the sample data
    public CafeService(Path dataDir) {
        this.storage = new CafeStorage(dataDir);
        load();
    }

    // check the username and password and log the user in
    // it throws an error if the login is wrong or the account is disabled
    public User login(String username, String password) {
        String name = clean(username);
        String attempt = password == null ? "" : password;
        for (User user : users) {
            if (user.getUsername().equalsIgnoreCase(name)
                    && PasswordUtil.hash(user.getUsername(), attempt).equals(user.getPasswordHash())) {
                if (!user.isEnabled()) {
                    throw new IllegalArgumentException("This account is disabled. Please contact an Admin.");
                }
                currentUser = user;
                log("LOGIN", user.getFullName() + " signed in");
                return user;
            }
        }
        throw new IllegalArgumentException("Invalid username or password.");
    }

    // log the current user out
    public void logout() {
        log("LOGOUT", currentUser == null ? "" : currentUser.getFullName() + " signed out");
        currentUser = null;
    }

    // get the user who is logged in
    public User getCurrentUser() {
        return currentUser;
    }

    // get a copy of the list of users
    public List<User> getUsers() {
        return new ArrayList<>(users);
    }

    // make a new user account
    // it checks the info first and throws an error if something is wrong
    public User addUser(String fullName, String username, String password, Role role) {
        String name = clean(fullName);
        String uname = clean(username);
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Full name is required.");
        }
        if (uname.isEmpty()) {
            throw new IllegalArgumentException("Username is required.");
        }
        if (uname.contains(" ")) {
            throw new IllegalArgumentException("Username cannot contain spaces.");
        }
        if (password == null || password.length() < 4) {
            throw new IllegalArgumentException("Password must be at least 4 characters.");
        }
        if (role == null) {
            throw new IllegalArgumentException("Choose a role.");
        }
        if (findUser(uname) != null) {
            throw new IllegalArgumentException("That username is already taken.");
        }
        User user = new User(String.format("U-%03d", nextUserNumber++), uname,
                PasswordUtil.hash(uname, password), name, role, true);
        users.add(user);
        storage.saveUsers(users);
        log("USER_CREATE", "Created account " + uname + " (" + role.getLabel() + ")");
        return user;
    }

    // change the name, role, and enabled status of a user
    // we must always keep at least one enabled admin
    public void updateUser(User target, String fullName, Role role, boolean enabled) {
        String name = clean(fullName);
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Full name is required.");
        }
        if (role == null) {
            throw new IllegalArgumentException("Choose a role.");
        }
        boolean wasEnabledAdmin = target.getRole() == Role.ADMIN && target.isEnabled();
        boolean staysEnabledAdmin = role == Role.ADMIN && enabled;
        if (wasEnabledAdmin && !staysEnabledAdmin && countEnabledAdmins() <= 1) {
            throw new IllegalArgumentException("At least one enabled Admin account must remain.");
        }
        if (target == currentUser && !enabled) {
            throw new IllegalArgumentException("You cannot disable the account you are logged in with.");
        }
        target.setFullName(name);
        target.setRole(role);
        target.setEnabled(enabled);
        storage.saveUsers(users);
        log("USER_UPDATE", "Updated " + target.getUsername() + ": " + role.getLabel()
                + ", " + (enabled ? "enabled" : "disabled"));
    }

    // give a user a new password
    public void resetPassword(User target, String newPassword) {
        if (newPassword == null || newPassword.length() < 4) {
            throw new IllegalArgumentException("Password must be at least 4 characters.");
        }
        target.setPasswordHash(PasswordUtil.hash(target.getUsername(), newPassword));
        storage.saveUsers(users);
        log("PASSWORD_RESET", "Reset password for " + target.getUsername());
    }

    // get a copy of the menu list, cheapest first
    public List<MenuItem> getMenu() {
        List<MenuItem> list = new ArrayList<>(menu);
        MenuSorter.sortByPrice(list);
        return list;
    }

    // find a menu item by its name (returns null if not found)
    public MenuItem findMenuItem(String name) {
        for (MenuItem item : menu) {
            if (item.getName().equalsIgnoreCase(clean(name))) {
                return item;
            }
        }
        return null;
    }

    // add a new item to the menu (without a picture)
    public MenuItem addMenuItem(String name, Category category, double price) {
        return addMenuItem(name, category, price, null);
    }

    // add a new item to the menu, imagePath can be null if there is no picture
    public MenuItem addMenuItem(String name, Category category, double price, String imagePath) {
        String n = clean(name);
        validateMenuItem(n, category, price, null);
        MenuItem item = new MenuItem(nextMenuId++, n, category, price);
        item.setImagePath(imagePath);
        menu.add(item);
        storage.saveMenu(menu);
        log("MENU_ADD", "Added menu item " + n + " (" + money(price) + ")");
        return item;
    }

    // change the name, category, and price of a menu item (the picture stays the same)
    public void updateMenuItem(MenuItem item, String name, Category category, double price) {
        updateMenuItem(item, name, category, price, item.getImagePath());
    }

    // change the name, category, price, and picture of a menu item
    // imagePath can be null to remove the picture
    public void updateMenuItem(MenuItem item, String name, Category category, double price, String imagePath) {
        String n = clean(name);
        validateMenuItem(n, category, price, item);
        item.update(n, category, price);
        item.setImagePath(imagePath);
        storage.saveMenu(menu);
        log("MENU_UPDATE", "Updated menu item " + n + " (" + money(price) + ")");
    }

    // copy a picture the manager chose into the app's "images/menu" folder
    // we keep our own copy, so the picture still works if the original file is moved or deleted
    // it gives back the new path, for example "images/menu/1733900000000_espresso.png"
    public String saveMenuPicture(File source) {
        if (source == null || !source.isFile()) {
            throw new IllegalArgumentException("Please choose a picture file.");
        }
        try {
            Path folder = Paths.get("images", "menu");
            Files.createDirectories(folder);
            // add the time to the name, so two pictures with the same name do not replace each other
            String safeName = source.getName().replaceAll("[^A-Za-z0-9._-]", "_");
            Path target = folder.resolve(System.currentTimeMillis() + "_" + safeName);
            Files.copy(source.toPath(), target, StandardCopyOption.REPLACE_EXISTING);
            // save the path with "/" so it works on every computer
            return "images/menu/" + target.getFileName();
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not save the picture: " + e.getMessage());
        }
    }

    // remove an item from the menu
    public void deleteMenuItem(MenuItem item) {
        menu.remove(item);
        storage.saveMenu(menu);
        log("MENU_DELETE", "Deleted menu item " + item.getName());
    }

    // check if the menu item info is okay
    // "editing" is the item we are changing (null if it is a new item)
    private void validateMenuItem(String name, Category category, double price, MenuItem editing) {
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Item name is required.");
        }
        if (category == null) {
            throw new IllegalArgumentException("Choose a category.");
        }
        if (Double.isNaN(price) || price <= 0) {
            throw new IllegalArgumentException("Price must be greater than zero.");
        }
        MenuItem existing = findMenuItem(name);
        if (existing != null && existing != editing) {
            throw new IllegalArgumentException("A menu item with that name already exists.");
        }
    }

    // get the id that the next order will use
    public int getNextOrderId() {
        return nextOrderId;
    }

    // make a new order and put it at the back of the waiting queue
    public Order placeOrder(String customerName, List<OrderLine> lines) {
        String customer = clean(customerName);
        if (customer.isEmpty()) {
            throw new IllegalArgumentException("Customer name is required.");
        }
        if (lines == null || lines.isEmpty()) {
            throw new IllegalArgumentException("Add at least one item to the order.");
        }
        String staff = currentUser == null ? "Unknown" : currentUser.getFullName();
        Order order = new Order(nextOrderId++, customer, staff, settings.getTaxRate(), new ArrayList<>(lines));
        allOrders.add(order);
        waitingQueue.enqueue(order);
        storage.saveOrders(allOrders);
        log("ENQUEUE", "Added Order #" + order.getId() + " for " + customer);
        return order;
    }

    // DEQUEUE: take the first waiting order out of the queue and start preparing it
    public Order dequeueNext() {
        Order next = waitingQueue.dequeue();
        if (next == null) {
            throw new IllegalStateException("The waiting queue is empty.");
        }
        next.setStatus(OrderStatus.PREPARING);
        preparingOrders.add(next);
        storage.saveOrders(allOrders);
        log("DEQUEUE", "Order #" + next.getId() + " taken for preparation");
        return next;
    }

    // PUSH: mark a preparing order as completed and put it on top of the stack
    public void completeOrder(Order order) {
        if (!preparingOrders.remove(order)) {
            throw new IllegalStateException("Only orders that are being prepared can be completed.");
        }
        order.setStatus(OrderStatus.COMPLETED);
        order.setCompletedAt(LocalDateTime.now());
        completedStack.push(order);
        storage.saveOrders(allOrders);
        log("COMPLETE", "Order #" + order.getId() + " completed (" + money(order.getTotal()) + ")");
    }

    // POP: take the newest completed order off the stack and move it back to preparing
    public Order undoLastCompleted() {
        // an order that has a refund cannot go back to preparing (the money was already given back)
        Order top = completedStack.peek();
        if (top != null && !top.getRefunds().isEmpty()) {
            throw new IllegalStateException("Order #" + top.getId() + " has a refund, so it cannot be undone.");
        }
        Order last = completedStack.pop();
        if (last == null) {
            throw new IllegalStateException("There are no completed orders to undo.");
        }
        last.setStatus(OrderStatus.PREPARING);
        last.setCompletedAt(null);
        preparingOrders.add(last);
        storage.saveOrders(allOrders);
        log("UNDO", "Order #" + last.getId() + " moved back to Preparing");
        return last;
    }

    // take a waiting order out of the queue and mark it as cancelled
    public void cancelOrder(Order order) {
        if (order.getStatus() != OrderStatus.WAITING || !waitingQueue.remove(order)) {
            throw new IllegalStateException("Only waiting orders can be cancelled.");
        }
        order.setStatus(OrderStatus.CANCELLED);
        storage.saveOrders(allOrders);
        log("CANCEL", "Order #" + order.getId() + " cancelled");
    }

    // get the waiting orders (the first one in the queue is first in the list)
    public List<Order> getWaitingOrders() {
        return waitingQueue.toList();
    }

    // get the orders that are being prepared
    public List<Order> getPreparingOrders() {
        return new ArrayList<>(preparingOrders);
    }

    // get the completed orders (the newest one is first in the list)
    public List<Order> getRecentlyCompleted() {
        return completedStack.toList();
    }

    // get every order ever made (the oldest one is first)
    public List<Order> getAllOrders() {
        return new ArrayList<>(allOrders);
    }

    // get how many orders are waiting or being prepared
    public int getActiveQueueCount() {
        return waitingQueue.size() + preparingOrders.size();
    }

    // ---- refunds ----

    // find the completed orders that still have something to refund
    // the text can be an order number (like 1003 or #1003), a customer name, or an item (empty shows all)
    // the newest order is first, and only 100 orders are given so the list stays short
    public List<Order> findRefundableOrders(String text) {
        requireRefundPermission();
        String query = clean(text).toLowerCase().replace("#", "");
        List<Order> found = new ArrayList<>();
        for (int i = allOrders.size() - 1; i >= 0 && found.size() < 100; i--) {
            Order order = allOrders.get(i);
            if (!order.canBeRefunded()) {
                continue;
            }
            String haystack = (order.getId() + " " + order.getCustomerName() + " " + order.getItemsSummary())
                    .toLowerCase();
            if (query.isEmpty() || haystack.contains(query)) {
                found.add(order);
            }
        }
        return found;
    }

    // work out how much money will be given back for the chosen quantities (the tax is included)
    // the map has the item name and how many of it are refunded
    // it throws an error if the choice is not allowed
    public double calculateRefundAmount(Order order, Map<String, Integer> quantities) {
        double total = 0;
        for (Refund.Line line : buildRefundLines(order, quantities)) {
            total += line.getAmount();
        }
        return total;
    }

    // ask for a refund of an order that was already paid
    // the staff asks, but it only goes through if the manager code is right
    // the refund is saved in the database first, then it is added to the order (so the transaction
    // history and the reports show it), and a log is made
    public Refund requestRefund(Order order, Map<String, Integer> quantities, String reason, String managerCode) {
        requireRefundPermission();
        if (refundSetupError != null) {
            throw new IllegalStateException("Refunds are not available because the database has a problem: "
                    + refundSetupError);
        }
        // check the choice and the reason first
        String why = clean(reason);
        if (why.length() < 3) {
            throw new IllegalArgumentException("Write the reason for the refund (at least 3 letters).");
        }
        if (why.length() > 255) {
            throw new IllegalArgumentException("The reason is too long (255 letters at most).");
        }
        List<Refund.Line> lines = buildRefundLines(order, quantities);

        // then check the manager code
        if (!anyManagerHasCode()) {
            throw new IllegalStateException("No manager code has been set yet. "
                    + "A manager must set one in the Refunds tab first.");
        }
        User manager = findManagerByCode(managerCode);
        if (manager == null) {
            log("REFUND_DENIED", "Wrong manager code for a refund of Order #" + order.getId());
            throw new InvalidManagerCodeException("The manager code is not correct.");
        }

        // save in the database first, if this fails nothing changes in the app
        Refund refund = new Refund(nextRefundId, order.getId(), order.getCreatedAt(), lines, why,
                currentUser.getFullName(), manager.getFullName(), LocalDateTime.now());
        storage.saveRefund(refund);
        nextRefundId++;
        order.addRefund(refund);
        refunds.add(refund);
        log("REFUND", "Refund #" + refund.getId() + " for Order #" + order.getId() + " (" + money(refund.getTotal())
                + ": " + refund.getItemsSummary() + "). Reason: " + why + ". Approved by " + manager.getFullName());
        return refund;
    }

    // get all the refunds (the newest one is first)
    // only the roles that can open the transaction history are allowed
    public List<Refund> getRefunds() {
        if (currentUser == null || !currentUser.getRole().canViewTransactionHistory()) {
            throw new IllegalStateException("You do not have permission to view the refund history.");
        }
        List<Refund> copy = new ArrayList<>(refunds);
        copy.sort(Comparator.comparing(Refund::getRefundedAt).reversed()
                .thenComparing(Comparator.comparingInt(Refund::getId).reversed()));
        return copy;
    }

    // find the order of a refund (null if it is not found)
    public Order getOrderOfRefund(Refund refund) {
        for (Order order : allOrders) {
            if (order.getRefunds().contains(refund)) {
                return order;
            }
        }
        return null;
    }

    // check if the manager who is logged in already has a manager code
    public boolean currentManagerHasCode() {
        return currentUser != null && managerCodes.containsKey(currentUser.getUserId());
    }

    // the manager who is logged in sets or changes his manager code (4 to 8 digits)
    public void setMyManagerCode(String code) {
        if (currentUser == null || !currentUser.getRole().canApproveRefund()) {
            throw new IllegalStateException("Only a manager can set a manager code.");
        }
        String clean = clean(code);
        if (!clean.matches("\\d{4,8}")) {
            throw new IllegalArgumentException("The manager code must be 4 to 8 digits (numbers only).");
        }
        // two managers cannot have the same code, or we would not know who approved
        for (User other : users) {
            if (other != currentUser && other.getRole().canApproveRefund() && managerCodes.containsKey(other.getUserId())
                    && managerCodes.get(other.getUserId()).equals(PasswordUtil.hash(other.getUsername(), clean))) {
                throw new IllegalArgumentException("Choose a different code.");
            }
        }
        storage.saveManagerCode(currentUser.getUserId(), PasswordUtil.hash(currentUser.getUsername(), clean));
        managerCodes.put(currentUser.getUserId(), PasswordUtil.hash(currentUser.getUsername(), clean));
        log("MANAGER_CODE", currentUser.getFullName() + " changed the manager code");
    }

    // stop the user if he is not allowed to ask for a refund
    private void requireRefundPermission() {
        if (currentUser == null || !currentUser.getRole().canRequestRefund()) {
            throw new IllegalStateException("Only the cafe staff can ask for a refund.");
        }
    }

    // check if at least one enabled manager has a manager code
    private boolean anyManagerHasCode() {
        for (User u : users) {
            if (u.getRole().canApproveRefund() && u.isEnabled() && managerCodes.containsKey(u.getUserId())) {
                return true;
            }
        }
        return false;
    }

    // find the enabled manager who owns this code (null if no one has it)
    private User findManagerByCode(String code) {
        String attempt = clean(code);
        if (attempt.isEmpty()) {
            return null;
        }
        for (User u : users) {
            String saved = managerCodes.get(u.getUserId());
            if (u.getRole().canApproveRefund() && u.isEnabled() && saved != null
                    && saved.equals(PasswordUtil.hash(u.getUsername(), attempt))) {
                return u;
            }
        }
        return null;
    }

    // make the refund lines from the chosen quantities and check that they are allowed
    private List<Refund.Line> buildRefundLines(Order order, Map<String, Integer> quantities) {
        if (order == null || order.getStatus() != OrderStatus.COMPLETED) {
            throw new IllegalArgumentException("Only completed (paid) orders can be refunded.");
        }
        List<Refund.Line> lines = new ArrayList<>();
        // the quantity that is left to refund after this refund, to know if the order is finished
        boolean somethingLeft = false;
        for (OrderLine line : order.getLines()) {
            int chosen = quantities.getOrDefault(line.getItemName(), 0);
            int refundable = order.getRefundableQuantity(line);
            if (chosen < 0) {
                throw new IllegalArgumentException("The quantity cannot be negative.");
            }
            if (chosen > refundable) {
                throw new IllegalArgumentException("Only " + refundable + " of " + line.getItemName()
                        + " can still be refunded.");
            }
            if (chosen > 0) {
                // the money for the item plus its tax, in cents
                double amount = Math.round(line.getUnitPrice() * chosen * (100 + order.getTaxRate())) / 100.0;
                lines.add(new Refund.Line(line.getItemName(), chosen, amount));
            }
            if (refundable - chosen > 0) {
                somethingLeft = true;
            }
        }
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("Choose at least one item to refund.");
        }

        // never give back more than what is left of the paid total
        // when the last items are refunded, the refunds add up to the exact total that the customer paid
        double sum = 0;
        for (Refund.Line line : lines) {
            sum += line.getAmount();
        }
        double remaining = Math.round((order.getTotal() - order.getRefundedAmount()) * 100) / 100.0;
        double target = somethingLeft ? Math.min(Math.round(sum * 100) / 100.0, remaining) : remaining;
        double difference = Math.round((target - sum) * 100) / 100.0;
        if (difference != 0) {
            Refund.Line last = lines.remove(lines.size() - 1);
            lines.add(new Refund.Line(last.getItemName(), last.getQuantity(),
                    Math.round((last.getAmount() + difference) * 100) / 100.0));
        }
        return lines;
    }

    // ---- reports, settings, and logs ----

    // make the sales report for one date
    public DailySalesReport generateDailyReport(LocalDate date) {
        return DailySalesReport.build(date, allOrders);
    }

    // make the sales report from one date to another date (both dates are included)
    public SalesRangeReport generateRangeReport(LocalDate from, LocalDate to) {
        return SalesRangeReport.build(from, to, allOrders);
    }

    // get the cafe settings
    public AppSettings getSettings() {
        return settings;
    }

    // change the cafe name, address, and tax rate
    public void updateSettings(String cafeName, String address, double taxRate) {
        String name = clean(cafeName);
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Cafe name is required.");
        }
        if (Double.isNaN(taxRate) || taxRate < 0 || taxRate > 100) {
            throw new IllegalArgumentException("Tax rate must be between 0 and 100.");
        }
        settings.setCafeName(name);
        settings.setAddress(clean(address));
        settings.setTaxRate(taxRate);
        storage.saveSettings(settings);
        log("SETTINGS", "Updated cafe profile and tax rate (" + taxRate + "%)");
    }

    // get a copy of the logs (the oldest one is first)
    public List<ActionLog> getLogs() {
        return new ArrayList<>(logs);
    }

    // ---- helper methods ----

    // save a log entry for the current user
    private void log(String action, String details) {
        if (currentUser == null) {
            return; // no one is logged in (like when the sample data is made)
        }
        ActionLog entry = new ActionLog(LocalDateTime.now(), currentUser.getUsername(),
                currentUser.getRole().getLabel(), action, details);
        logs.add(entry);
        storage.appendLog(entry);
    }

    // find a user by username (returns null if not found)
    private User findUser(String username) {
        for (User u : users) {
            if (u.getUsername().equalsIgnoreCase(username)) {
                return u;
            }
        }
        return null;
    }

    // count how many admins are enabled
    private int countEnabledAdmins() {
        int count = 0;
        for (User u : users) {
            if (u.getRole() == Role.ADMIN && u.isEnabled()) {
                count++;
            }
        }
        return count;
    }

    // remove the spaces at the start and end of the text (null becomes empty)
    private static String clean(String text) {
        return text == null ? "" : text.trim();
    }

    // turn a number into money text like ₱1,234.50
    private static String money(double amount) {
        return String.format("₱%,.2f", amount);
    }

    // load all the saved data from the files
    private void load() {
        users.addAll(storage.loadUsers());
        menu.addAll(storage.loadMenu());
        allOrders.addAll(storage.loadOrders());
        loadRefunds();
        settings = storage.loadSettings();
        logs.addAll(storage.loadLogs());
        logs.sort(Comparator.comparing(ActionLog::getTimestamp));

        // if there are no users, make a default admin account
        if (users.isEmpty()) {
            users.add(new User("U-001", "admin", PasswordUtil.hash("admin", "admin123"),
                    "Admin User", Role.ADMIN, true));
            storage.saveUsers(users);
        }
        // find the biggest order id so the next one is bigger
        for (Order order : allOrders) {
            nextOrderId = Math.max(nextOrderId, order.getId() + 1);
        }
        // find the biggest menu id so the next one is bigger
        for (MenuItem item : menu) {
            nextMenuId = Math.max(nextMenuId, item.getId() + 1);
        }
        // find the biggest user number from ids like U-001
        Pattern idPattern = Pattern.compile("U-(\\d+)");
        for (User user : users) {
            Matcher matcher = idPattern.matcher(user.getUserId());
            if (matcher.matches()) {
                nextUserNumber = Math.max(nextUserNumber, Integer.parseInt(matcher.group(1)) + 1);
            }
        }
        rebuildStructures();
    }

    // load the refunds and the manager codes from the database and put each refund on its order
    // if the database has a problem, the app still starts but refunds are turned off (the message is kept)
    private void loadRefunds() {
        try {
            managerCodes.putAll(storage.loadManagerCodes());
            for (Refund refund : storage.loadRefunds()) {
                nextRefundId = Math.max(nextRefundId, refund.getId() + 1);
                // a refund belongs to the order with the same id AND the same time it was made
                // (so old refunds never go to a new order after the data folder was deleted)
                for (Order order : allOrders) {
                    if (order.getId() == refund.getOrderId()
                            && order.getCreatedAt().withNano(0).equals(refund.getOrderCreatedAt().withNano(0))) {
                        order.addRefund(refund);
                        refunds.add(refund);
                        break;
                    }
                }
            }
        } catch (RuntimeException e) {
            refundSetupError = e.getCause() != null ? e.getCause().getMessage() : e.getMessage();
            System.err.println("Refunds are turned off: " + refundSetupError);
        }
    }

    // fill the queue, the preparing list, and the stack again from the saved orders
    // waiting orders go back in the queue in the order they were placed
    // orders completed today go back on the stack in the order they were completed
    private void rebuildStructures() {
        waitingQueue.clear();
        preparingOrders.clear();
        completedStack.clear();

        LocalDate today = LocalDate.now();
        List<Order> completedToday = new ArrayList<>();
        for (Order order : allOrders) {
            switch (order.getStatus()) {
                case WAITING:
                    waitingQueue.enqueue(order);
                    break;
                case PREPARING:
                    preparingOrders.add(order);
                    break;
                case COMPLETED:
                    if (order.getCompletedAt() != null && order.getCompletedAt().toLocalDate().equals(today)) {
                        completedToday.add(order);
                    }
                    break;
                default:
                    break;
            }
        }
        // sort by completed time so the newest ends up on top
        completedToday.sort(Comparator.comparing(Order::getCompletedAt));
        for (Order order : completedToday) {
            completedStack.push(order);
        }
    }

    // save all the data to the files
    private void saveEverything() {
        storage.saveUsers(users);
        storage.saveMenu(menu);
        storage.saveOrders(allOrders);
        storage.saveSettings(settings);
        storage.saveLogs(logs);
    }

    // ---- only for SampleData (same package) ----

    // add an order directly with a chosen time and status, and make the logs for it
    Order seedOrder(String customer, User staff, List<OrderLine> lines, LocalDateTime created,
                    OrderStatus status, LocalDateTime completed) {
        Order order = new Order(nextOrderId++, customer, staff.getFullName(), settings.getTaxRate(),
                lines, created, status, completed);
        allOrders.add(order);
        int id = order.getId();
        seedLog(created, staff, "ENQUEUE", "Added Order #" + id + " for " + customer);
        if (status == OrderStatus.PREPARING || status == OrderStatus.COMPLETED) {
            seedLog(created.plusMinutes(2), staff, "DEQUEUE", "Order #" + id + " taken for preparation");
        }
        if (status == OrderStatus.COMPLETED && completed != null) {
            seedLog(completed, staff, "COMPLETE", "Order #" + id + " completed (" + money(order.getTotal()) + ")");
        }
        if (status == OrderStatus.CANCELLED) {
            seedLog(created.plusMinutes(3), staff, "CANCEL", "Order #" + id + " cancelled");
        }
        return order;
    }

    // add one log entry with a chosen time and user
    void seedLog(LocalDateTime time, User actor, String action, String details) {
        logs.add(new ActionLog(time, actor.getUsername(), actor.getRole().getLabel(), action, details));
    }
}