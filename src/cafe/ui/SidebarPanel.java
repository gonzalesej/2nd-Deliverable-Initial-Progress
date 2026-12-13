package cafe.ui;

import javax.swing.*;
import javax.swing.plaf.basic.BasicToggleButtonUI;
import java.awt.*;
import java.awt.event.ItemEvent;

// This class is a menu on the left side with the chosen page on the right side.
class SidebarPanel extends JPanel {
    // the pages are stacked on top of each other, and only one is shown
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    // the column of menu buttons (one column, as many rows as we need)
    private final JPanel menu = new JPanel(new GridLayout(0, 1, 0, 4));
    // only one menu button can be selected at a time
    private final ButtonGroup group = new ButtonGroup();
    // shows how long the open page took to load
    private final JLabel timeLabel = new JLabel();

    // make the empty sidebar, the pages are added with addPage
    SidebarPanel() {
        super(new BorderLayout());

        menu.setOpaque(false);
        // the wrapper keeps the buttons at the top, so they do not stretch to fill the height
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(Theme.BROWN);
        sidebar.setBorder(Theme.pad(8));
        sidebar.setPreferredSize(new Dimension(180, 0));
        sidebar.add(menu, BorderLayout.NORTH);
        timeLabel.setForeground(new Color(0x81C784)); // light green, easy to read on brown
        timeLabel.setFont(timeLabel.getFont().deriveFont(Font.BOLD));
        timeLabel.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        sidebar.add(timeLabel, BorderLayout.SOUTH);

        add(sidebar, BorderLayout.WEST);
        add(content, BorderLayout.CENTER);
    }

    // add a menu button and the page it opens (the first page added is shown first)
    void addPage(String title, JComponent page) {
        content.add(page, title);

        JToggleButton button = new JToggleButton(title);
        // use the basic style so our colors also show with the Windows look
        button.setUI(new BasicToggleButtonUI());
        button.setContentAreaFilled(false);
        // this must come after the line above, or the background color is not painted
        button.setOpaque(true);
        button.setFocusPainted(false);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        button.setFont(button.getFont().deriveFont(Font.BOLD, 13f));
        paint(button, false);

        // highlight the button of the page that is open
        button.addItemListener(e -> paint(button, e.getStateChange() == ItemEvent.SELECTED));
        button.addActionListener(e -> {
            cards.show(content, title);
            // reload the page's data each time it is opened
            load(title, page);
        });
        group.add(button);
        menu.add(button);

        if (group.getButtonCount() == 1) {
            button.setSelected(true);
            load(title, page);
        }
    }

    // reload a page and show how long it took (the execution time)
    private void load(String title, JComponent page) {
        if (page instanceof Refreshable) {
            long start = System.nanoTime();
            ((Refreshable) page).refresh();
            ExecTime.show(page, title, start);
        }
    }

    // write the execution time at the bottom of the menu
    void showTime(String action, String time) {
        timeLabel.setText("<html>Execution time<br>" + action + ":<br>" + time + "</html>");
    }

    // change the colors of a menu button
    private void paint(JToggleButton button, boolean selected) {
        button.setBackground(selected ? Theme.LIGHT_BROWN : Theme.BROWN);
        button.setForeground(selected ? Theme.BROWN : Color.WHITE);
    }
}