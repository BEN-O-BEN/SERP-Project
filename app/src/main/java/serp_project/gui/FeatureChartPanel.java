package serp_project.gui;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;
import java.util.Map;

/**
 * Minimal, dependency-free horizontal bar chart. Satisfies the
 * "implementation should also include visualization of your results"
 * requirement for both tasks without pulling in a charting library:
 *
 * - Distinctive Features / Sub-Headings mode: bars show "number of systems
 *   having the feature" — the exact ranking the assignment asks for.
 * - Relevance Ranking (normal search) mode: bars show relevance score per
 *   source, so visualization isn't limited to the two assignment tasks.
 */
public class FeatureChartPanel extends JPanel {

    private List<Map.Entry<String, Integer>> data = List.of();
    private String title = "";

    public void setData(String title, List<Map.Entry<String, Integer>> data) {
        this.title = title;
        this.data = data;
        revalidate();
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        int rows = Math.max(data.size(), 1);
        return new Dimension(420, 40 + rows * 28);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int width = getWidth();
        int leftMargin = 190;
        int rightMargin = 60;
        int rowHeight = 28;
        int top = 30;

        g2.setFont(g2.getFont().deriveFont(Font.BOLD, 14f));
        g2.setColor(Color.DARK_GRAY);
        g2.drawString(title, 10, 18);

        if (data.isEmpty()) {
            g2.setFont(g2.getFont().deriveFont(Font.PLAIN, 12f));
            g2.drawString("No results yet — run a search to see a chart here.", 10, top + 10);
            return;
        }

        int maxValue = data.stream().mapToInt(Map.Entry::getValue).max().orElse(1);
        int barAreaWidth = Math.max(width - leftMargin - rightMargin, 50);

        g2.setFont(g2.getFont().deriveFont(Font.PLAIN, 12f));

        int y = top;
        for (Map.Entry<String, Integer> entry : data) {

            String label = entry.getKey();
            if (label.length() > 28) {
                label = label.substring(0, 26) + "...";
            }

            int barWidth = (int) ((entry.getValue() / (double) maxValue) * barAreaWidth);

            g2.setColor(new Color(66, 133, 244));
            g2.fillRoundRect(leftMargin, y, Math.max(barWidth, 2), rowHeight - 8, 6, 6);

            g2.setColor(Color.DARK_GRAY);
            g2.drawString(label, 5, y + rowHeight - 12);
            g2.drawString(String.valueOf(entry.getValue()), leftMargin + barWidth + 6, y + rowHeight - 12);

            y += rowHeight;
        }
    }
}
