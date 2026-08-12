package serp_project.gui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Cell renderer for the live concurrency table. Two jobs, both cosmetic:
 *
 * <ul>
 *   <li>The <b>Status</b> column renders as a rounded, colored <em>pill badge</em>
 *       — green "Done", amber "Processing", gray "Queued" — so state is legible
 *       at a glance.</li>
 *   <li>Every other column gets a soft status tint (amber in-flight, green done,
 *       zebra striping while queued) so a whole row's progress reads instantly and
 *       the completion-order interleaving stays unmistakable.</li>
 * </ul>
 *
 * <p>Thread-safe as long as it is only installed on a {@code JTable} that is
 * itself only mutated from the Event Dispatch Thread.
 */
final class StatusCellRenderer extends DefaultTableCellRenderer {

    private final PillLabel pill = new PillLabel();

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
                                                   boolean isSelected, boolean hasFocus,
                                                   int row, int column) {

        if (!(table.getModel() instanceof LiveTaskTableModel model)) {
            return super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
        }

        LiveTaskTableModel.Status status = model.statusAt(row);
        Color rowTint = isSelected
                ? table.getSelectionBackground()
                : switch (status) {
                    case PROCESSING -> UiTheme.PROCESSING_BG;
                    case DONE -> UiTheme.DONE_BG;
                    case QUEUED -> (row % 2 == 0) ? UiTheme.ROW_BASE : UiTheme.ROW_ALT;
                };

        // Status column -> pill badge floating on the row tint.
        if (column == 2) {
            pill.configure(status, rowTint);
            return pill;
        }

        JLabel label = (JLabel) super.getTableCellRendererComponent(
                table, value, isSelected, hasFocus, row, column);
        label.setBackground(rowTint);
        label.setForeground(isSelected ? table.getSelectionForeground() : UiTheme.TEXT);
        label.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));

        // Center the numeric "Time" and "Finished #" columns; left-align the rest.
        label.setHorizontalAlignment(column >= 3 ? SwingConstants.CENTER : SwingConstants.LEADING);

        // Truncate long titles (column 0) at the renderer level so the table stays readable.
        if (column == 0 && value != null) {
            String title = model.titleAt(row);
            if (title.length() > 60) {
                label.setText(title.substring(0, 58) + "...");
                label.setToolTipText(title);
            } else {
                label.setToolTipText(null);
            }
        }

        label.setFont(UiTheme.BASE_FONT);
        label.setOpaque(true);
        return label;
    }

    /** A JLabel that paints a rounded, colored badge behind its (centered) text. */
    private static final class PillLabel extends JLabel {
        private Color pillBg = UiTheme.PILL_QUEUED_BG;
        private Color rowTint = UiTheme.ROW_BASE;

        PillLabel() {
            setHorizontalAlignment(SwingConstants.CENTER);
            setFont(UiTheme.PILL_FONT);
            setOpaque(false);
        }

        void configure(LiveTaskTableModel.Status status, Color rowTint) {
            this.rowTint = rowTint;
            switch (status) {
                case DONE -> { pillBg = UiTheme.PILL_DONE_BG; setForeground(UiTheme.PILL_DONE_FG); setText("Done"); }
                case PROCESSING -> { pillBg = UiTheme.PILL_PROCESSING_BG; setForeground(UiTheme.PILL_PROCESSING_FG); setText("Processing"); }
                case QUEUED -> { pillBg = UiTheme.PILL_QUEUED_BG; setForeground(UiTheme.PILL_QUEUED_FG); setText("Queued"); }
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Fill the row tint first so the pill sits on the same background as its row.
            g2.setColor(rowTint);
            g2.fillRect(0, 0, getWidth(), getHeight());

            // Center a pill sized to the text.
            Dimension text = getPreferredSize();
            int padX = 12, padY = 3;
            int pw = Math.min(getWidth() - 8, text.width + padX * 2);
            int ph = Math.min(getHeight() - 8, getFontMetrics(getFont()).getHeight() + padY * 2);
            int px = (getWidth() - pw) / 2;
            int py = (getHeight() - ph) / 2;

            g2.setColor(pillBg);
            g2.fillRoundRect(px, py, pw, ph, ph, ph);
            g2.dispose();

            // Let the label paint its (centered) text on top.
            super.paintComponent(g);
        }
    }
}
