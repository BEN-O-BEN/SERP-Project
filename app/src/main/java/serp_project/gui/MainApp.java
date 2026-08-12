package serp_project.gui;

import javax.swing.SwingUtilities;

/**
 * Application entry point (see {@code app/build.gradle} -> {@code mainClass}).
 *
 * <p>Installs the FlatLaf light theme (blue accent) via {@link ThemeSetup}
 * <em>before</em> any Swing component is created, then builds the main window
 * on the Event Dispatch Thread.
 */
public class MainApp {

    public static void main(String[] args) {
        // Look-and-feel must be set before components are created.
        ThemeSetup.install();

        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}
