package cafe.ui;

import javax.swing.*;
import java.awt.*;

// This class shows the execution time: how long the computer took to do an action.
// How to use it:
//     long start = System.nanoTime();
//     ... the work ...
//     ExecTime.show(this, "Name of the action", start);
final class ExecTime {

    // private so no one can make an object of this class
    private ExecTime() {
    }

    // show the time that passed since "start"
    static void show(Component source, String action, long start) {
        double ms = (System.nanoTime() - start) / 1_000_000.0;
        String time = String.format("%.3f ms", ms);

        // admin and manager: show it at the bottom of the left menu
        SidebarPanel sidebar = (SidebarPanel) SwingUtilities.getAncestorOfClass(SidebarPanel.class, source);
        if (sidebar != null) {
            sidebar.showTime(action, time);
        } else if (source instanceof StaffOrderPanel) {
            // the staff has no left menu, so use the message line at the bottom
            ((StaffOrderPanel) source).showTime(action, time);
        }
    }
}
