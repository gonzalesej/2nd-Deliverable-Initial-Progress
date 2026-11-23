package cafe.ui;

import cafe.model.ActionLog;
import cafe.service.CafeService;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

// This class is the System Logs tab for the admin.
// It shows who did what and when, the newest first, with a search box and pages.
class SystemLogsPanel extends JPanel implements Refreshable {
    // the service we use to get the logs
    private final CafeService service;
    // the box where the admin types the search text
    private final JTextField searchField = new JTextField(30);
    // the label that shows how many entries were found
    private final JLabel countLabel = new JLabel(" ");
    // the table that shows 14 rows per page
    private final PagedTable paged = new PagedTable(14, "Timestamp", "User", "Role", "Action", "Details");

    // make the whole system logs screen
    SystemLogsPanel(CafeService service) {
        super(new BorderLayout(10, 10));
        this.service = service;
        setBorder(Theme.pad(12));

        // top row: the title, the search box, and the count
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.add(Theme.sectionTitle("SYSTEM LOGS"));
        top.add(Box.createHorizontalStrut(20));
        top.add(new JLabel("Search:"));
        top.add(searchField);
        top.add(countLabel);
        add(top, BorderLayout.NORTH);

        // the table in the middle
        Theme.setColumnWidths(paged.getTable(), 190, 100, 100, 130, 520);
        add(paged, BorderLayout.CENTER);

        // search again every time the text changes
        Theme.onChange(searchField, this::refresh);
        refresh();
    }

    // reload the logs and show only the ones that match the search text
    @Override
    public void refresh() {
        String query = searchField.getText().trim().toLowerCase();
        List<ActionLog> logs = service.getLogs();
        List<Object[]> rows = new ArrayList<>();
        for (int i = logs.size() - 1; i >= 0; i--) { // newest first
            ActionLog log = logs.get(i);
            // join all the text of the log so we can search in it
            String haystack = (log.getUsername() + " " + log.getRoleLabel() + " " + log.getAction() + " "
                    + log.getDetails()).toLowerCase();
            // skip the logs that do not match the search
            if (!query.isEmpty() && !haystack.contains(query)) {
                continue;
            }
            rows.add(new Object[]{log.getTimestamp().format(Theme.LOG_TIME), log.getUsername(),
                    log.getRoleLabel(), log.getAction(), log.getDetails()});
        }
        paged.setRows(rows);
        countLabel.setText("   " + rows.size() + " entries");
    }
}