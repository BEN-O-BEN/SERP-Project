package serp_project.gui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import java.awt.BorderLayout;
import java.awt.Cursor;

/**
 * A card whose body collapses to just a clickable header — a lightweight
 * "dropdown" section. Used to tuck the search/analysis controls and the
 * live-concurrency monitor out of the way so the <em>results and
 * visualization</em> (the program's actual output) dominate the window.
 *
 * <p>Purely cosmetic container: it shows/hides an existing component and never
 * touches the concurrency engine, the extractors, or any data.
 */
final class CollapsibleSection extends CardPanel {

    private final JButton header = new JButton();
    private final JComponent body;
    private final String title;
    private boolean expanded;
    private Runnable onToggle; // optional: notified after each expand/collapse

    CollapsibleSection(String title, JComponent body, boolean expanded) {
        super(new BorderLayout(0, 8), 14);
        this.title = title;
        this.body = body;
        this.expanded = expanded;

        header.setHorizontalAlignment(JButton.LEFT);
        header.setFont(UiTheme.SECTION_FONT.deriveFont(14f));
        header.setForeground(UiTheme.ACCENT_DARK);
        header.setFocusPainted(false);
        header.setContentAreaFilled(false);
        header.setBorderPainted(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        header.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        header.setToolTipText("Click to show or hide this section");
        header.addActionListener(e -> setExpanded(!this.expanded));

        add(header, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);

        applyState();
    }

    /** Register a callback run after every expand/collapse (e.g. to reposition a split divider). */
    void setOnToggle(Runnable onToggle) {
        this.onToggle = onToggle;
    }

    boolean isExpanded() {
        return expanded;
    }

    /** Show or hide the body, re-laying out the enclosing window. */
    void setExpanded(boolean expand) {
        this.expanded = expand;
        applyState();
        revalidate();
        repaint();
        if (onToggle != null) onToggle.run();
    }

    private void applyState() {
        body.setVisible(expanded);
        header.setText((expanded ? "▾   " : "▸   ") + title);
    }
}
