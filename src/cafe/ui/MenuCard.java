package cafe.ui;

import cafe.model.Category;
import cafe.model.MenuItem;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

// This class is a small card for one menu item.
// It shows a picture area, the name, the price, and a button.
class MenuCard extends JPanel {

    // make the card for one menu item
    // buttonText is the text on the button, onClick runs when the card or the button is clicked
    MenuCard(MenuItem item, String buttonText, Consumer<MenuItem> onClick) {
        super(new BorderLayout(0, 4));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.LIGHT_BROWN),
                BorderFactory.createEmptyBorder(6, 6, 6, 6)));

        // the name, the price, and the button
        JLabel name = new JLabel(item.getName(), SwingConstants.CENTER);
        name.setFont(name.getFont().deriveFont(Font.BOLD));
        JLabel price = new JLabel(Theme.peso(item.getPrice()), SwingConstants.CENTER);
        JButton button = new JButton(buttonText);
        button.setFocusPainted(false);
        button.addActionListener(e -> onClick.accept(item));

        // put the three of them in one column
        JPanel info = new JPanel(new GridLayout(3, 1, 0, 2));
        info.setOpaque(false);
        info.add(name);
        info.add(price);
        info.add(button);

        // picture in the middle, info at the bottom
        add(new ImageBox(item), BorderLayout.CENTER);
        add(info, BorderLayout.SOUTH);

        // clicking anywhere on the card also works
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                onClick.accept(item);
            }
        });
        setPreferredSize(new Dimension(150, 150));
    }

    // this small class is a fake picture: a colored box with the initials of the item
    // (we can replace it with real photos later)
    private static class ImageBox extends JPanel {
        // the color of the box
        private final Color color;
        // the letters shown in the box
        private final String initials;

        // make the box for one menu item
        ImageBox(MenuItem item) {
            this.color = colorFor(item.getCategory());
            this.initials = initialsOf(item.getName());
            setOpaque(false);
            setPreferredSize(new Dimension(100, 56));
        }

        // choose the color using the category
        private static Color colorFor(Category category) {
            switch (category) {
                case COFFEE:
                    return new Color(0x6D4C41);
                case NON_COFFEE:
                    return new Color(0x00897B);
                default:
                    return new Color(0xEF8F3C);
            }
        }

        // get the first letter of the first two words (example: "Butter Croissant" becomes "BC")
        private static String initialsOf(String name) {
            StringBuilder sb = new StringBuilder();
            for (String word : name.trim().split("\\s+")) {
                if (!word.isEmpty() && sb.length() < 2) {
                    sb.append(Character.toUpperCase(word.charAt(0)));
                }
            }
            return sb.toString();
        }

        // draw the box and the letters
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            // make the edges smooth
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            // draw the colored box with round corners
            g2.setColor(color);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            // draw the white letters in the middle of the box
            g2.setColor(Color.WHITE);
            g2.setFont(getFont().deriveFont(Font.BOLD, 24f));
            FontMetrics fm = g2.getFontMetrics();
            int x = (getWidth() - fm.stringWidth(initials)) / 2;
            int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(initials, x, y);
            g2.dispose();
        }
    }
}