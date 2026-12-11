package cafe;

import cafe.service.CafeService;
import cafe.ui.LoginFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.nio.file.Paths;

// This class is the start of the program.
// It opens the data folder and shows the login window.
public class Main {

    // the program starts here
    public static void main(String[] args) {
        // try to use the look of the computer (Windows, Mac, and so on)
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // the default look is fine too
        }
        // make the window in the Swing thread
        SwingUtilities.invokeLater(() -> {
            // the data is saved in the "data" folder
            CafeService service = new CafeService(Paths.get("data"));
            new LoginFrame(service).setVisible(true);
        });
    }
}   