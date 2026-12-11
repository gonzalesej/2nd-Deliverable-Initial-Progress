package cafe.ui;

import cafe.model.Category;
import cafe.model.MenuItem;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.swing.*;

// This class is a small card for one menu item.
// It shows the picture (or colored letters if there is no picture), the name, the price, and a button.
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
        setPreferredSize(new Dimension(150, 290));
    }

    // load a picture file so it can be drawn (gives null if there is no picture or it cannot be read)
    // we remember pictures we already loaded, so the menu does not read the same file again and again
    private static final Map<String, BufferedImage> PICTURE_CACHE = new HashMap<>();

    static BufferedImage loadPicture(String path) {
        if (path == null || path.isEmpty()) {
            return null;
        }
        File file = new File(path);
        if (!file.isFile()) {
            return null; // the file was deleted or moved, so we show the letters instead
        }
        String key = file.getAbsolutePath() + "|" + file.lastModified();
        if (PICTURE_CACHE.containsKey(key)) {
            return PICTURE_CACHE.get(key);
        }
        BufferedImage picture = null;
        try {
            picture = ImageIO.read(file);
        } catch (IOException e) {
            // a broken picture file, we show the letters instead
        }
        PICTURE_CACHE.put(key, picture);
        return picture;
    }

    // this small class is the picture area of the card
    // if the item has a picture we draw it, if not we draw a colored box with the initials of the item
    private static class ImageBox extends JPanel {
        // the color of the box
        private final Color color;
        // the letters shown in the box
        private final String initials;
        // the real picture of the item (null if there is none)
        private final BufferedImage picture;
        // the picture already resized to fit the box (made again only if the box size changes)
        private BufferedImage sharp;

        // make the box for one menu item
        ImageBox(MenuItem item) {
            this.color = colorFor(item.getCategory());
            this.initials = initialsOf(item.getName());
            this.picture = loadPicture(item.getImagePath());
            setOpaque(false);
            setPreferredSize(new Dimension(100, 200));
        }

        // make a picture smaller in a few steps (half size each time), so it stays smooth and sharp
        // (making a big photo tiny in one step looks rough)
        private static BufferedImage smoothResize(BufferedImage source, int targetW, int targetH) {
            BufferedImage current = source;
            int w = source.getWidth();
            int h = source.getHeight();
            do {
                w = Math.max(targetW, w / 2);
                h = Math.max(targetH, h / 2);
                if (w <= targetW || h <= targetH) {
                    w = targetW;
                    h = targetH;
                }
                BufferedImage next = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = next.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g.drawImage(current, 0, 0, w, h, null);
                g.dispose();
                current = next;
            } while (w != targetW || h != targetH);
            return current;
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

        // draw the picture, or the box and the letters
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            // make the edges smooth
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();

            if (picture != null) {
                // cut everything to a box with round corners
                g2.clip(new RoundRectangle2D.Float(0, 0, w, h, 16, 16));
                // make the picture big enough to fill the WHOLE box (no empty space),
                // without stretching it: the extra part is cut off evenly from both sides
                double scale = Math.max((double) w / picture.getWidth(), (double) h / picture.getHeight());
                int pw = Math.max(1, (int) Math.ceil(picture.getWidth() * scale));
                int ph = Math.max(1, (int) Math.ceil(picture.getHeight() * scale));
                if (sharp == null || sharp.getWidth() != pw || sharp.getHeight() != ph) {
                    sharp = smoothResize(picture, pw, ph); // only done again when the size changes
                }
                g2.drawImage(sharp, (w - pw) / 2, (h - ph) / 2, null);
                g2.dispose();
                return;
            }

            // no picture: draw the colored box with round corners
            g2.setColor(color);
            g2.fillRoundRect(0, 0, w, h, 14, 14);
            // draw the white letters in the middle of the box
            g2.setColor(Color.WHITE);
            g2.setFont(getFont().deriveFont(Font.BOLD, 24f));
            FontMetrics fm = g2.getFontMetrics();
            int x = (w - fm.stringWidth(initials)) / 2;
            int y = (h - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(initials, x, y);
            g2.dispose();
        }
    }
}
