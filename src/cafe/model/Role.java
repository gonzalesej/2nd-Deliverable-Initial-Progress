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