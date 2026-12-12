package cafe.ui;

import cafe.service.CafeService;

import javax.swing.*;
import java.awt.*;

// This class is the window of the refund screen (it only holds the RefundPanel).
// It is modal, so the staff finishes or closes the refund before going back to the orders.
class RefundDialog extends JDialog {

    // make the window and show the refund screen inside it
    // "onDone" gets the message to show after a refund was done
    RefundDialog(Window owner, CafeService service, java.util.function.Consumer<String> onDone) {
        super(owner, "Refund a Paid Order", ModalityType.APPLICATION_MODAL);
        add(new RefundPanel(service, onDone));
        pack();
        setMinimumSize(new Dimension(820, 640));
        setLocationRelativeTo(owner);
    }
}
