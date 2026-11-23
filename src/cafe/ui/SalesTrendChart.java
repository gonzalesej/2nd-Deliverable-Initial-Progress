package cafe.ui;

import javax.swing.*;
import java.awt.*;

// This class draws a line chart of the revenue per hour (from 6:00 to 21:00).
// We draw it by hand so we do not need any extra library.
class SalesTrendChart extends JPanel {
    // the first and last hour that we show in the chart
    private static final int FIRST_HOUR = 6;
    private static final int LAST_HOUR = 21;

    // the money for each hour in the chart
    private double[] points = new double[LAST_HOUR - FIRST_HOUR + 1];

    // make the chart with a white background
    SalesTrendChart() {
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(500, 260));
    }

    // give the chart new data
    // hourly has 24 values (one for each hour of the day)
    // the hours outside 6 to 21 are added to the nearest end
    void setData(double[] hourly) {
        points = new double[LAST_HOUR - FIRST_HOUR + 1];
        for (int hour = 0; hour < 24; hour++) {
            int index = Math.min(LAST_HOUR, Math.max(FIRST_HOUR, hour)) - FIRST_HOUR;
            points[index] += hourly[hour];
        }
        repaint();
    }

    // draw the chart
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        // make the edges smooth
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // the space around the chart
        int left = 62;
        int right = 20;
        int top = 16;
        int bottom = 30;
        // the width and height of the drawing area
        int w = getWidth() - left - right;
        int h = getHeight() - top - bottom;
        // if the panel is too small, do not draw
        if (w <= 0 || h <= 0) {
            g2.dispose();
            return;
        }

        // find the biggest amount so we know how tall the chart should be
        double max = 0;
        for (double p : points) {
            max = Math.max(max, p);
        }
        double step = niceStep(max);
        int lines = Math.max(1, (int) Math.ceil(max / step));
        double axisMax = lines * step;

        g2.setFont(getFont().deriveFont(11f));
        FontMetrics fm = g2.getFontMetrics();

        // horizontal grid lines with amounts
        for (int i = 0; i <= lines; i++) {
            int y = top + h - (int) Math.round(h * (i * step) / axisMax);
            g2.setColor(new Color(0xE0E0E0));
            g2.drawLine(left, y, left + w, y);
            g2.setColor(Color.DARK_GRAY);
            String label = String.format("%,.0f", i * step);
            g2.drawString(label, left - 8 - fm.stringWidth(label), y + fm.getAscent() / 2 - 2);
        }

        // find the x and y place of each point
        int n = points.length;
        int[] xs = new int[n];
        int[] ys = new int[n];
        for (int i = 0; i < n; i++) {
            xs[i] = left + (int) Math.round(w * i / (double) (n - 1));
            ys[i] = top + h - (int) Math.round(h * points[i] / axisMax);
        }

        // hour labels every 3 hours
        g2.setColor(Color.DARK_GRAY);
        for (int hour = FIRST_HOUR; hour <= LAST_HOUR; hour += 3) {
            String label = hour + ":00";
            g2.drawString(label, xs[hour - FIRST_HOUR] - fm.stringWidth(label) / 2, top + h + 18);
        }

        // the line and its dots
        g2.setColor(Theme.BROWN);
        g2.setStroke(new BasicStroke(2.2f));
        g2.drawPolyline(xs, ys, n);
        for (int i = 0; i < n; i++) {
            g2.fillOval(xs[i] - 3, ys[i] - 3, 6, 6);
        }

        // if there is no sales, show a message in the middle
        if (max == 0) {
            g2.setColor(Color.GRAY);
            String message = "No completed orders for this date.";
            g2.drawString(message, left + (w - fm.stringWidth(message)) / 2, top + h / 2);
        }
        g2.dispose();
    }

    // choose a nice step for the grid lines so there are about 5 lines or less
    private static double niceStep(double max) {
        double[] steps = {100, 200, 250, 500, 1000, 2000, 2500, 5000, 10000, 20000, 50000};
        for (double step : steps) {
            if (max / step <= 5) {
                return step;
            }
        }
        return 100000;
    }
}