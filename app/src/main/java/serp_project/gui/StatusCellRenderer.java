package serp_project.gui;

import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;

/**
 * Cell renderer for the live concurrency table. Applies status-dependent colors
 * so the thread interleaving is unmistakable at a glance: amber rows are
 * in-flight, green rows are done, and the "Finished #" column shows the
 * completion order — distinctly different from the row order (submission order).
 *
 * <p>Thread-safe as long as it is only installed on a {@code JTable} that is
 * itself only mutated from the Event Dispatch Thread.
 */
final class StatusCellRenderer extends DefaultTableCellRenderer {

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
                                                   boolean isSelected, boolean hasFocus,
                                                   int row, int column) {

        JLabel label = (JLabel) super.getTableCellRendererComponent(
                table, value, isSelected, hasFocus, row, column);

        if (!(table.getModel() instanceof LiveTaskTableModel model)) {
            return label;
        }

        LiveTaskTableModel.Status status = model.statusAt(row);

        if (isSelected) {
            label.setBackground(table.getSelectionBackground());
            label.setForeground(table.getSelectionForeground());
        } else {
            Color bg = switch (status) {
                case PROCESSING -> UiTheme.PROCESSING_BG;
                case DONE -> UiTheme.DONE_BG;
                case QUEUED -> (row % 2 == 0) ? UiTheme.ROW_BASE : UiTheme.ROW_ALT;
            };
            label.setBackground(bg);
            label.setForeground(UiTheme.TEXT);
        }

        // Truncate long titles (column 0) at the renderer level so the table stays readable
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
}
