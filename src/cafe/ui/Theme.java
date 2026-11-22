package cafe.ui;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;

// This class keeps the colors, the date formats, and small helper methods
// that are shared by all the screens.
final class Theme {
    // the colors we use in the app
    static final Color BROWN = new Color(0x4E342E);
    static final Color LIGHT_BROWN = new Color(0xD7CCC8);
    static final Color GREEN = new Color(0x2E7D32);
    static final Color ORANGE = new Color(0xE65100);
    static final Color RED = new Color(0xC62828);

    // the formats for showing the date and time
    static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("MMM dd, yyyy hh:mm a");
    static final DateTimeFormatter LOG_TIME = DateTimeFormatter.ofPattern("MMM dd, yyyy hh:mm:ss a");
    static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("EEE, MMM dd yyyy  hh:mm:ss a");
    static final DateTimeFormatter SHORT_TIME = DateTimeFormatter.ofPattern("hh:mm a");

    // private so no one can make an object of this class
    private Theme() {
    }

    // change a number into peso text with the peso sign (example: ₱1,250.00)
    static String peso(double amount) {
        return String.format("₱%,.2f", amount);
    }

    // change a number into percent text (12.0 becomes "12%", 12.5 becomes "12.5%")
    static String percent(double rate) {
        return rate == Math.rint(rate) ? String.format("%.0f%%", rate) : String.format("%.1f%%", rate);
    }

    // make a table model that the user cannot edit
    static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    // make a table with our style (only one row can be selected)
    static JTable createTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(26);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setFont(table.getTableHeader().getFont().deriveFont(Font.BOLD));
        return table;
    }

    // set the width of each column of a table
    static void setColumnWidths(JTable table, int... widths) {
        for (int i = 0; i < widths.length && i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    // make an empty border (space) with the same size on all sides
    static Border pad(int size) {
        return BorderFactory.createEmptyBorder(size, size, size, size);
    }

    // make a box border with a title and some space inside
    static Border titled(String title) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(BorderFactory.createLineBorder(LIGHT_BROWN), title),
                BorderFactory.createEmptyBorder(4, 8, 8, 8));
    }

    // make a bold label for a section title
    static JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 15f));
        return label;
    }

    // make a box with a big number and a small caption (for the dashboard numbers)
    static JPanel statCard(String caption, JLabel valueLabel) {
        JPanel card = new JPanel(new BorderLayout(0, 4));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LIGHT_BROWN),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        // small gray caption on top, big number in the middle
        JLabel captionLabel = new JLabel(caption, SwingConstants.CENTER);
        captionLabel.setForeground(Color.GRAY);
        valueLabel.setHorizontalAlignment(SwingConstants.CENTER);
        valueLabel.setFont(valueLabel.getFont().deriveFont(Font.BOLD, 24f));
        card.add(captionLabel, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    // change the price text into a number
    // it throws an error if the text is not a number
    static double parsePrice(String text) {
        try {
            // remove the commas first (example: "1,200" becomes "1200")
            return Double.parseDouble(text.trim().replace(",", ""));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Price must be a number, for example 120 or 120.50.");
        }
    }

    // show an error message box
    static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    // show an information message box
    static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Notice", JOptionPane.INFORMATION_MESSAGE);
    }

    // show a yes or no box (gives true if the user clicks yes)
    static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Please confirm",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    // run the action every time the text in the field changes
    static void onChange(JTextField field, Runnable action) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            // when text is added
            @Override
            public void insertUpdate(DocumentEvent e) {
                action.run();
            }

            // when text is removed
            @Override
            public void removeUpdate(DocumentEvent e) {
                action.run();
            }

            // when the style of the text changes
            @Override
            public void changedUpdate(DocumentEvent e) {
                action.run();
            }
        });
    }
}