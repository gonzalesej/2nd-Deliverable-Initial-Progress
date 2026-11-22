package cafe.model;

// This enum lists the categories of the items in the menu.
// Each category has a label that we show on the screen.
public enum Category {
    COFFEE("Coffee"),
    NON_COFFEE("Non-Coffee"),
    PASTRIES("Pastries");

    // the text we show for the category
    private final String label;

    // save the label when the category is made
    Category(String label) {
        this.label = label;
    }

    // get the label text
    public String getLabel() {
        return label;
    }

    // show the label when we print the category
    @Override
    public String toString() {
        return label;
    }
}