package serp_project.gui;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;
import java.util.Enumeration;

/**
 * Application entry point (see {@code app/build.gradle} -> {@code mainClass}).
 *
 * <p>Installs the platform look-and-feel and a consistent app-wide font
 * <em>before</em> any Swing component is created, then builds the main window
 * on the Event Dispatch Thread.
 */
public class MainApp {

    public static void main(String[] args) {
        // Look-and-feel + global font must be set before components are created.
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Fall back to the cross-platform L&F — cosmetic only.
        }
        applyGlobalFont(UiTheme.BASE_FONT);

        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }

    /** Set a single default font across every Swing component class. */
    private static void applyGlobalFont(java.awt.Font font) {
        FontUIResource f = new FontUIResource(font);
        Enumeration<Object> keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object key = keys.nextElement();
            if (UIManager.get(key) instanceof FontUIResource) {
                UIManager.put(key, f);
            }
        }
    }
}
