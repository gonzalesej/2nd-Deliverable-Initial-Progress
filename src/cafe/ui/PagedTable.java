package cafe.ui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

// This class is a table that shows only a few rows per page.
// It has "<" and ">" buttons under it and a label like "Page 1 of 24".
class PagedTable extends JPanel {
    // the model that holds the rows shown right now
    private final DefaultTableModel model;
    // the table that we show on the screen
    private final JTable table;
    // how many rows are shown in one page
    private final int pageSize;
    // the buttons to go to the previous and next page
    private final JButton previous = new JButton("<");
    private final JButton next = new JButton(">");
    // the label that shows the page number
    private final JLabel pageLabel = new JLabel();
    // all the rows of the table (not only the ones on this page)
    private List<Object[]> rows = new ArrayList<>();
    // the page we are on now (0 is the first page)
    private int page = 0;

    // make the paged table with the page size and the column names
    PagedTable(int pageSize, String... columns) {
        super(new BorderLayout(0, 6));
        this.pageSize = pageSize;
        this.model = Theme.readOnlyModel(columns);
        this.table = Theme.createTable(model);

        // the bar under the table with the two buttons and the label
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        bar.add(previous);
        bar.add(pageLabel);
        bar.add(next);
        // go back one page (only if we are not on the first page)
        previous.addActionListener(e -> {
            if (page > 0) {
                page--;
                showPage();
            }
        });
        // go forward one page (only if we are not on the last page)
        next.addActionListener(e -> {
            if (page < pageCount() - 1) {
                page++;
                showPage();
            }
        });

        // table in the middle, buttons at the bottom
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(bar, BorderLayout.SOUTH);
        showPage();
    }

    // get the table inside (so other classes can use it)
    JTable getTable() {
        return table;
    }

    // replace all the rows and go back to the first page
    void setRows(List<Object[]> newRows) {
        rows = new ArrayList<>(newRows);
        page = 0;
        showPage();
    }

    // count how many pages there are (at least 1)
    private int pageCount() {
        return Math.max(1, (rows.size() + pageSize - 1) / pageSize);
    }

    // show the rows of the current page and update the buttons
    private void showPage() {
        model.setRowCount(0);
        // find the first and last row of this page
        int from = page * pageSize;
        int to = Math.min(rows.size(), from + pageSize);
        for (int i = from; i < to; i++) {
            model.addRow(rows.get(i));
        }
        pageLabel.setText("Page " + (page + 1) + " of " + pageCount());
        // turn off the buttons when there is no page to go to
        previous.setEnabled(page > 0);
        next.setEnabled(page < pageCount() - 1);
    }
}