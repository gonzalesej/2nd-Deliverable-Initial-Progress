package cafe.ui;

// This interface is for screens that can reload their data.
// It is called when the tab of the screen is opened.
interface Refreshable {
    // reload the data and update the screen
    void refresh();
}