package serp_project.gui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;

/**
 * Cell renderer for the presence matrix. Column 0 (item titles) stays
 * left-aligned with soft zebra striping; feature columns are center-aligned and
 * show an accent-blue checkmark where a feature is present, with a faint tint on
 * absent cells so the grid reads at a glance.
 */
final class PresenceCellRenderer extends DefaultTableCellRenderer {

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
                                                   boolean isSelected, boolean hasFocus,
                                                   int row, int column) {

        JLabel label = (JLabel) super.getTableCellRendererComponent(
                table, value, isSelected, hasFocus, row, column);

        label.setFont(UiTheme.BASE_FONT);
        label.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));

        Color zebra = (row % 2 == 0) ? UiTheme.ROW_BASE : UiTheme.ROW_ALT;

        if (column == 0) {
            // Item title column: left-aligned, zebra background.
            label.setHorizontalAlignment(JLabel.LEFT);
            label.setBackground(zebra);
            label.setForeground(UiTheme.TEXT);
        } else {
            // Feature columns: center the checkmark, accent it, shade absent cells.
            label.setHorizontalAlignment(JLabel.CENTER);
            boolean present = value != null && !value.toString().isBlank();
            label.setBackground(present ? zebra : UiTheme.ABSENT_BG);
            label.setForeground(present ? UiTheme.ACCENT : UiTheme.MUTED);
        }

        label.setOpaque(true);
        return label;
    }
}
