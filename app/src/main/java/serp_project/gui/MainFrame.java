package serp_project.gui;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;

/**
 * Main window. A thin shell: a padded content pane holding a {@link JTabbedPane}
 * with one {@link AnalysisPanel} per assignment part. Each tab keeps its own
 * loaded dataset and results, so Part 1 and Part 2 can be run and compared
 * without clobbering each other.
 *
 * <p>All the real work — the two-step load/run flow and the live concurrency
 * view — lives in {@link AnalysisPanel}; this class just arranges the tabs.
 */
public class MainFrame extends JFrame {

    public MainFrame() {
        setTitle("SERP Feature Analysis — Concurrent Extraction");
        setSize(1200, 820);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(UiTheme.CANVAS);
        tabs.addTab("Part 1 · Distinctive features of crime-reporting papers",
                AnalysisPanel.forPart1());
        tabs.addTab("Part 2 · Sub-headings of deep-learning journal papers",
                AnalysisPanel.forPart2());
        tabs.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        getContentPane().setBackground(UiTheme.CANVAS);
        setLayout(new BorderLayout());
        add(tabs, BorderLayout.CENTER);
    }
}
