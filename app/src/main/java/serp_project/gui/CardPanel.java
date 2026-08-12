package serp_project.gui;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

/**
 * A light "card": a rounded white surface with a subtle border, sitting on the
 * window's gray canvas so grouped controls and results read as distinct panels
 * rather than one flat gray sheet. Purely cosmetic container.
 *
 * <p>Not final: {@link CollapsibleSection} extends it to add a fold-away header.
 */
class CardPanel extends JPanel {

    private final int arc;
    private Color accentStripe; // optional colored left edge

    CardPanel(LayoutManager layout) {
        this(layout, 14);
    }

    CardPanel(LayoutManager layout, int arc) {
        super(layout);
        this.arc = arc;
        setOpaque(false);
        setBackground(UiTheme.SURFACE);
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
    }

    /** Add a colored accent stripe down the card's left edge (e.g. the banner). */
    CardPanel withAccentStripe(Color color) {
        this.accentStripe = color;
        setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 14));
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth(), h = getHeight();
        g2.setColor(getBackground());
        g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);
        g2.setColor(UiTheme.CARD_BORDER);
        g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);

        if (accentStripe != null) {
            g2.setColor(accentStripe);
            g2.fillRoundRect(0, 0, 8, h - 1, arc, arc);
            g2.fillRect(4, 0, 4, h - 1); // square off the right side of the stripe
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
