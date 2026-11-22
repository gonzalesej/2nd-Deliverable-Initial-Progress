package cafe.model;

// This class keeps the settings of the cafe.
// It has the name, the address, and the tax rate.
public class AppSettings {
    // the name of the cafe
    private String cafeName = "Cafe Aroma";
    // the address of the cafe
    private String address = "123 Coffee Street, Your City";
    // the tax rate in percent
    private double taxRate = 12.0;

    // get the cafe name
    public String getCafeName() {
        return cafeName;
    }

    // change the cafe name
    public void setCafeName(String cafeName) {
        this.cafeName = cafeName;
    }

    // get the address
    public String getAddress() {
        return address;
    }

    // change the address
    public void setAddress(String address) {
        this.address = address;
    }

    // get the tax rate
    public double getTaxRate() {
        return taxRate;
    }

    // change the tax rate
    public void setTaxRate(double taxRate) {
        this.taxRate = taxRate;
    }
}