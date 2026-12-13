package cafe.model;

// This enum lists the roles of the users in the app.
// Each role has a label that we show on the screen.
public enum Role {
    ADMIN("Admin"),
    MANAGER("Manager"),
    STAFF("Cafe Staff");

    // the text we show for the role
    private final String label;

    // save the label when the role is made
    Role(String label) {
        this.label = label;
    }

    // the cafe staff asks for refunds at the counter, and the admin can do it too
    public boolean canRequestRefund() {
        return this == STAFF || this == ADMIN;
    }

    // a manager or an admin can approve a refund (with their manager code)
    public boolean canApproveRefund() {
        return this == MANAGER || this == ADMIN;
    }

    // only the roles that can open the transaction history can see the refunds
    public boolean canViewTransactionHistory() {
        return this == MANAGER || this == ADMIN;
    }

    // get the label text
    public String getLabel() {
        return label;
    }

    // show the label when we print the role
    @Override
    public String toString() {
        return label;
    }
}