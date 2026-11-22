package cafe.model;

// This class is one item in the menu.
// It has an id, a name, a category, and a price.
public class MenuItem {
    // the id of the item (it cannot change)
    private final int id;
    // the name of the item
    private String name;
    // the category of the item
    private Category category;
    // the price of the item
    private double price;

    // make a new menu item with all the info
    public MenuItem(int id, String name, Category category, double price) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.price = price;
    }

    // get the id
    public int getId() {
        return id;
    }

    // get the name
    public String getName() {
        return name;
    }

    // get the category
    public Category getCategory() {
        return category;
    }

    // get the price
    public double getPrice() {
        return price;
    }

    // change the name, category, and price of the item
    public void update(String name, Category category, double price) {
        this.name = name;
        this.category = category;
        this.price = price;
    }

    // show the name when we print the item
    @Override
    public String toString() {
        return name;
    }
}