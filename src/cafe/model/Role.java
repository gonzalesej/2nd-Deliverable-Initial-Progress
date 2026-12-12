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

    // only the cafe staff can ask for a refund at the counter
    public boolean canRequestRefund() {
        return this == STAFF;
    }

    // only a manager can approve a refund (with the manager code)
    public boolean canApproveRefund() {
        return this == MANAGER;
    }

    // only the roles that can open the transaction history can see the refunds
    public boolean canViewTransactionHistory() {
        return this == MANAGER;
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