package cafe.model;

// This class is one item in the menu.
// It has an id, a name, a category, a price, and an optional picture.
public class MenuItem {
    // the id of the item (it cannot change)
    private final int id;
    // the name of the item
    private String name;
    // the category of the item
    private Category category;
    // the price of the item
    private double price;
    // where the picture file is saved, for example "images/menu/espresso.png"
    // it is null when the item has no picture (then the card shows the letters instead)
    private String imagePath;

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

    // get the picture path (null if there is no picture)
    public String getImagePath() {
        return imagePath;
    }

    // change the picture path (use null to remove the picture)
    public void setImagePath(String imagePath) {
        this.imagePath = (imagePath == null || imagePath.trim().isEmpty()) ? null : imagePath.trim();
    }

    // check if this item has a picture
    public boolean hasImage() {
        return imagePath != null;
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
