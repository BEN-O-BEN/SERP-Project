package serp_project.gui;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;
import java.util.Map;

/**
 * Minimal, dependency-free horizontal bar chart. Satisfies the
 * "implementation should also include visualization of your results"
 * requirement for both tasks without pulling in a charting library: bars show
 * the "number of systems having the feature" — the exact ranking the assignment
 * asks for, for both distinctive features (Part 1) and sub-headings (Part 2).
 *
 * <p>Styled to match the app theme: a titled card with a labeled count axis,
 * light gridlines, accent-blue bars, and a value label at the end of each bar.
 */
public class FeatureChartPanel extends JPanel {

    private List<Map.Entry<String, Integer>> data = List.of();
    private String title = "";

    private static final int LEFT   = 220; // room for feature labels
    private static final int RIGHT  = 56;  // room for the value at the bar end
    private static final int TOP    = 56;  // room for title + axis ticks
    private static final int BOTTOM = 40;  // room for the axis caption
    private static final int ROW_H  = 30;

    public FeatureChartPanel() {
        setBackground(UiTheme.SURFACE);
    }

    public void setData(String title, List<Map.Entry<String, Integer>> data) {
        this.title = title;
        this.data = data;
        revalidate();
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        int rows = Math.max(data.size(), 1);
        return new Dimension(560, TOP + BOTTOM + rows * ROW_H);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int width = getWidth();

        // --- Title -----------------------------------------------------------
        g2.setFont(UiTheme.SECTION_FONT.deriveFont(15f));
        g2.setColor(UiTheme.ACCENT_DARK);
        g2.drawString(title.isEmpty() ? "Ranked results" : title, 12, 24);

        if (data.isEmpty()) {
            g2.setFont(UiTheme.BASE_FONT);
            g2.setColor(UiTheme.MUTED);
            g2.drawString("No results yet — load a dataset and run the analysis to see a chart here.", 12, TOP);
            return;
        }

        int maxValue = data.stream().mapToInt(Map.Entry::getValue).max().orElse(1);
        int plotRight = width - RIGHT;
        int barAreaWidth = Math.max(plotRight - LEFT, 50);
        int plotBottom = TOP + data.size() * ROW_H;

        // --- Gridlines + count-axis ticks (nice 1/2/5 step) -----------------
        int step = niceStep(maxValue);
        g2.setFont(UiTheme.BASE_FONT.deriveFont(11f));
        for (int v = 0; v <= maxValue; v += step) {
            int x = LEFT + (int) ((v / (double) maxValue) * barAreaWidth);
            g2.setColor(v == 0 ? UiTheme.MUTED : UiTheme.GRID);
            g2.drawLine(x, TOP - 6, x, plotBottom);
            g2.setColor(UiTheme.MUTED);
            String tick = String.valueOf(v);
            g2.drawString(tick, x - g2.getFontMetrics().stringWidth(tick) / 2, TOP - 10);
        }

        // --- Bars + labels ---------------------------------------------------
        int y = TOP;
        for (Map.Entry<String, Integer> entry : data) {
            String label = entry.getKey();
            if (label.length() > 32) {
                label = label.substring(0, 30) + "…";
            }

            int barWidth = (int) ((entry.getValue() / (double) maxValue) * barAreaWidth);
            int barH = ROW_H - 10;
            int barY = y + 3;

            // Track (faint) then the accent bar on top.
            g2.setColor(UiTheme.ROW_ALT);
            g2.fillRoundRect(LEFT, barY, barAreaWidth, barH, 8, 8);
            g2.setColor(UiTheme.ACCENT);
            g2.fillRoundRect(LEFT, barY, Math.max(barWidth, 3), barH, 8, 8);

            // Feature label (right-aligned into the left gutter).
            g2.setFont(UiTheme.BASE_FONT.deriveFont(12f));
            g2.setColor(UiTheme.TEXT);
            int labelW = g2.getFontMetrics().stringWidth(label);
            g2.drawString(label, LEFT - 12 - labelW, y + ROW_H - 12);

            // Value at the end of the bar.
            g2.setFont(UiTheme.BOLD_FONT.deriveFont(12f));
            g2.setColor(UiTheme.ACCENT_DARK);
            g2.drawString(String.valueOf(entry.getValue()), LEFT + Math.max(barWidth, 3) + 8, y + ROW_H - 12);

            y += ROW_H;
        }

        // --- Axis baseline + caption ----------------------------------------
        g2.setColor(UiTheme.MUTED);
        g2.drawLine(LEFT, plotBottom, plotRight, plotBottom);
        g2.setFont(UiTheme.BASE_FONT.deriveFont(11f));
        String caption = "Number of papers (systems) having the feature";
        g2.drawString(caption, LEFT + (barAreaWidth - g2.getFontMetrics().stringWidth(caption)) / 2, plotBottom + 24);
    }

    /** A readable axis step (1, 2, 5, 10, …) giving roughly 4–8 ticks. */
    private static int niceStep(int maxValue) {
        if (maxValue <= 5) return 1;
        int rough = Math.max(1, maxValue / 5);
        int[] steps = {1, 2, 5, 10, 20, 25, 50, 100};
        for (int s : steps) {
            if (s >= rough) return s;
        }
        return rough;
    }
}
