package serp_project.gui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;

/**
 * Renderer for the ranked-summary table: soft zebra striping, a centered bold
 * accent count in the "# Papers" column, and centered rank numbers, so the
 * ranked answer reads as a polished result rather than a raw data dump.
 */
final class RankedCellRenderer extends DefaultTableCellRenderer {

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
                                                   boolean isSelected, boolean hasFocus,
                                                   int row, int column) {

        JLabel label = (JLabel) super.getTableCellRendererComponent(
                table, value, isSelected, hasFocus, row, column);

        label.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        label.setOpaque(true);

        Color zebra = (row % 2 == 0) ? UiTheme.ROW_BASE : UiTheme.ROW_ALT;
        if (isSelected) {
            label.setBackground(table.getSelectionBackground());
            label.setForeground(table.getSelectionForeground());
        } else {
            label.setBackground(zebra);
            label.setForeground(UiTheme.TEXT);
        }

        switch (column) {
            case 0 -> { // Rank
                label.setHorizontalAlignment(SwingConstants.CENTER);
                label.setFont(UiTheme.BASE_FONT);
                if (!isSelected) label.setForeground(UiTheme.MUTED);
            }
            case 2 -> { // # Papers (systems)
                label.setHorizontalAlignment(SwingConstants.CENTER);
                label.setFont(UiTheme.BOLD_FONT);
                if (!isSelected) label.setForeground(UiTheme.ACCENT_DARK);
            }
            default -> { // Feature / supporting papers
                label.setHorizontalAlignment(SwingConstants.LEADING);
                label.setFont(UiTheme.BASE_FONT);
            }
        }
        return label;
    }
}
