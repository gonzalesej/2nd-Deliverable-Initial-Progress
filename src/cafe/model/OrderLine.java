package cafe.model;

// This class is one line inside an order.
// It has the item name, the price of one item, and how many were ordered.
public class OrderLine {
    // the name of the item
    private final String itemName;
    // the price of one item
    private final double unitPrice;
    // how many of this item were ordered
    private int quantity;

    // make a line using a menu item (we copy its name and price)
    public OrderLine(MenuItem item, int quantity) {
        this(item.getName(), item.getPrice(), quantity);
    }

    // make a line using the name and price directly
    public OrderLine(String itemName, double unitPrice, int quantity) {
        this.itemName = itemName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    // get the item name
    public String getItemName() {
        return itemName;
    }

    // get the price of one item
    public double getUnitPrice() {
        return unitPrice;
    }

    // get the quantity
    public int getQuantity() {
        return quantity;
    }

    // add more to the quantity
    public void addQuantity(int extra) {
        this.quantity += extra;
    }

    // get the total price of this line (price times quantity)
    public double getSubtotal() {
        return unitPrice * quantity;
    }
}