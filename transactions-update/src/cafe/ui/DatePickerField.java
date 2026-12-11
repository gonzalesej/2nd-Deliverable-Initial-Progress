package cafe.ui;

import javax.swing.*;
import java.awt.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.Locale;

// This class is a small date picker made with plain Swing (no extra library).
// It has a text box that shows the date and a calendar button that opens a month calendar.
// The manager can click a day, or type the date like 12-02-26.
class DatePickerField extends JPanel {
    // the format shown in the box (example: 12-02-26)
    static final DateTimeFormatter SHOWN = DateTimeFormatter.ofPattern("MM-dd-yy");
    // the other formats that we also accept when the manager types the date
    private static final DateTimeFormatter[] ACCEPTED = {
            DateTimeFormatter.ofPattern("MM-dd-yy"),
            DateTimeFormatter.ofPattern("MM-dd-yyyy"),
            DateTimeFormatter.ISO_LOCAL_DATE // yyyy-MM-dd
    };

    // the box that shows the date
    private final JTextField field = new JTextField(8);
    // the button that opens the calendar
    private final JButton button = new JButton("\uD83D\uDCC5");
    // the popup that holds the calendar
    private final JPopupMenu popup = new JPopupMenu();
    // the label with the month and year at the top of the calendar
    private final JLabel monthLabel = new JLabel("", SwingConstants.CENTER);
    // the panel with the day buttons
    private final JPanel daysPanel = new JPanel(new GridLayout(0, 7, 2, 2));
    // the date that is chosen now
    private LocalDate date;
    // the month that the calendar is showing now
    private YearMonth shownMonth;
    // the code that runs when the chosen date changes (can be null)
    private Runnable changeListener;

    // make the date picker with a starting date
    DatePickerField(LocalDate start) {
        super(new FlowLayout(FlowLayout.LEFT, 4, 0));
        setOpaque(false);
        setDate(start);
        button.setFocusPainted(false);
        button.setMargin(new Insets(2, 6, 2, 6));
        button.setToolTipText("Choose a date from the calendar");
        button.addActionListener(e -> openCalendar());
        // when the manager types a date and presses Enter, we read it
        field.addActionListener(e -> readTypedDate());
        add(field);
        add(button);
        buildPopup();
    }

    // get the chosen date (it reads the typed text first)
    // it throws an error if the typed text is not a date
    LocalDate getDate() {
        readTypedDate();
        return date;
    }

    // run this code every time the chosen date changes
    void onChange(Runnable listener) {
        this.changeListener = listener;
    }

    // put a date in the box (it runs the change code only if the date is different)
    void setDate(LocalDate newDate) {
        boolean changed = date != null && !date.equals(newDate);
        date = newDate;
        field.setText(newDate.format(SHOWN));
        if (changed && changeListener != null) {
            changeListener.run();
        }
    }

    // read the text in the box, if it is wrong we go back to the last good date
    private void readTypedDate() {
        String text = field.getText().trim();
        for (DateTimeFormatter format : ACCEPTED) {
            try {
                setDate(LocalDate.parse(text, format));
                return;
            } catch (DateTimeParseException ignored) {
                // try the next format
            }
        }
        // none of the formats worked
        field.setText(date.format(SHOWN));
        Theme.error(this, "Enter the date like " + LocalDate.now().format(SHOWN) + " (MM-dd-yy).");
    }

    // make the top part of the popup (the arrows and the month name) and the day area
    private void buildPopup() {
        JButton prevYear = arrow("<<");
        JButton prevMonth = arrow("<");
        JButton nextMonth = arrow(">");
        JButton nextYear = arrow(">>");
        prevYear.addActionListener(e -> showMonth(shownMonth.minusYears(1)));
        prevMonth.addActionListener(e -> showMonth(shownMonth.minusMonths(1)));
        nextMonth.addActionListener(e -> showMonth(shownMonth.plusMonths(1)));
        nextYear.addActionListener(e -> showMonth(shownMonth.plusYears(1)));
        monthLabel.setFont(monthLabel.getFont().deriveFont(Font.BOLD));

        JPanel left = new JPanel(new GridLayout(1, 2, 2, 0));
        left.add(prevYear);
        left.add(prevMonth);
        JPanel right = new JPanel(new GridLayout(1, 2, 2, 0));
        right.add(nextMonth);
        right.add(nextYear);
        JPanel header = new JPanel(new BorderLayout(6, 0));
        header.add(left, BorderLayout.WEST);
        header.add(monthLabel, BorderLayout.CENTER);
        header.add(right, BorderLayout.EAST);

        // the Today button under the calendar
        JButton today = new JButton("Today");
        today.setFocusPainted(false);
        today.addActionListener(e -> choose(LocalDate.now()));
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        footer.add(today);

        JPanel box = new JPanel(new BorderLayout(0, 6));
        box.setBorder(Theme.pad(8));
        box.add(header, BorderLayout.NORTH);
        box.add(daysPanel, BorderLayout.CENTER);
        box.add(footer, BorderLayout.SOUTH);
        popup.add(box);
    }

    // make a small arrow button for the calendar header
    private static JButton arrow(String text) {
        JButton b = new JButton(text);
        b.setFocusPainted(false);
        b.setMargin(new Insets(1, 6, 1, 6));
        return b;
    }

    // open the calendar under the button, starting at the month of the chosen date
    private void openCalendar() {
        readTypedDate();
        showMonth(YearMonth.from(date));
        popup.show(field, 0, field.getHeight());
    }

    // draw the days of one month
    private void showMonth(YearMonth month) {
        shownMonth = month;
        monthLabel.setText(month.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + month.getYear());
        daysPanel.removeAll();

        // the names of the days (Sun to Sat)
        for (int i = 0; i < 7; i++) {
            DayOfWeek day = DayOfWeek.SUNDAY.plus(i);
            JLabel name = new JLabel(day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH), SwingConstants.CENTER);
            name.setForeground(Color.GRAY);
            daysPanel.add(name);
        }
        // empty boxes before the first day (the week starts on Sunday)
        int blanks = month.atDay(1).getDayOfWeek().getValue() % 7;
        for (int i = 0; i < blanks; i++) {
            daysPanel.add(new JLabel());
        }
        // one button for each day of the month
        for (int d = 1; d <= month.lengthOfMonth(); d++) {
            LocalDate day = month.atDay(d);
            JButton b = new JButton(String.valueOf(d));
            b.setFocusPainted(false);
            b.setMargin(new Insets(3, 0, 3, 0));
            b.setPreferredSize(new Dimension(36, 28));
            // the chosen day is brown, today is orange text
            if (day.equals(date)) {
                b.setBackground(Theme.BROWN);
                b.setForeground(Color.WHITE);
                b.setOpaque(true);
            } else if (day.equals(LocalDate.now())) {
                b.setForeground(Theme.ORANGE);
            }
            b.addActionListener(e -> choose(day));
            daysPanel.add(b);
        }
        daysPanel.revalidate();
        daysPanel.repaint();
        popup.pack();
    }

    // the manager clicked a day: put it in the box and close the calendar
    private void choose(LocalDate day) {
        setDate(day);
        popup.setVisible(false);
    }
}
