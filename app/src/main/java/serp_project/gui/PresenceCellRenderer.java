package serp_project.gui;

import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Component;

/**
 * Cell renderer for the presence matrix. Column 0 (item titles) stays left-aligned;
 * feature columns are center-aligned checkmarks. Absent features get a faint gray
 * background to make the grid easier to read at a glance.
 */
final class PresenceCellRenderer extends DefaultTableCellRenderer {

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
                                                   boolean isSelected, boolean hasFocus,
                                                   int row, int column) {

        JLabel label = (JLabel) super.getTableCellRendererComponent(
                table, value, isSelected, hasFocus, row, column);

        label.setFont(UiTheme.BASE_FONT);

        if (column == 0) {
            // Item title column: left-aligned, default background
            label.setHorizontalAlignment(JLabel.LEFT);
            label.setBackground(UiTheme.ROW_BASE);
        } else {
            // Feature columns: center the checkmark, shade absent cells
            label.setHorizontalAlignment(JLabel.CENTER);
            boolean present = value != null && !value.toString().isBlank();
            label.setBackground(present ? UiTheme.ROW_BASE : UiTheme.ABSENT_BG);
        }

        label.setForeground(UiTheme.TEXT);
        label.setOpaque(true);
        return label;
    }
}
