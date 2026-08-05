package serp_project.gui;

import javax.swing.SwingUtilities;

/**
 * Application entry point (see {@code app/build.gradle} -> {@code mainClass}).
 */
public class MainApp {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            new SearchController(frame);
            frame.setVisible(true);
        });
    }
}
