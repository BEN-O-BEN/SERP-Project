package serp_project.gui;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

/**
 * Main window. Two independent selectors make the tool dynamic rather than
 * hardcoded to the assignment's two example queries:
 *
 * - Source: where sources come from (Web Pages / Research Papers
 *   Files) — this is the "normal search vs research paper" toggle.
 * - Analysis: what to compute from those sources (Distinctive Features / Sub-Headings).
 * Any query can be typed in; nothing here is tied to "crime reporting" or
 * "deep learning" specifically — those are just example queries that
 * happen to exercise the Research Papers + Distinctive Features /
 * Sub-Headings combinations the assignment asks for.
 */
public class MainFrame extends JFrame {

    public enum SourceType { WEB, PAPER, COMBINED}

    public enum AnalysisType { DISTINCTIVE_FEATURES, SUB_HEADINGS }

    private final JTextField queryField = new JTextField(28);
    private final JSpinner sourceCountSpinner = new JSpinner(new SpinnerNumberModel(10, 10, 30, 1));
    private final JButton searchButton = new JButton("Search");

    private final JRadioButton webRadio = new JRadioButton("Web Pages", true);
    private final JRadioButton paperRadio = new JRadioButton("Research Papers");

    private final JRadioButton featuresRadio = new JRadioButton("Distinctive Features", true);
    private final JRadioButton headingsRadio = new JRadioButton("Sub-Headings");

    private final JRadioButton combinedRadio = new JRadioButton("Web Pages + Research Papers");

    private final JTextArea resultsArea = new JTextArea();
    private final FeatureChartPanel chartPanel = new FeatureChartPanel();
    private final JLabel statusLabel = new JLabel(" ");

    public MainFrame() {
        setTitle("SERP Analyzer — COS 202 Assignment 1");
        setSize(1150, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        buildUI();
    }

    private void buildUI() {

        setLayout(new BorderLayout(8, 8));

        JPanel topPanel = new JPanel();
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));
        topPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 0, 8));

        JPanel queryRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        queryRow.add(new JLabel("Query:"));
        queryRow.add(queryField);
        queryRow.add(new JLabel("Sources:"));
        queryRow.add(sourceCountSpinner);
        queryRow.add(searchButton);
        topPanel.add(queryRow);

        JPanel sourceRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        sourceRow.add(new JLabel("Source:"));
        ButtonGroup sourceGroup = new ButtonGroup();
        for (JRadioButton button : new JRadioButton[] {webRadio, paperRadio, combinedRadio}) {
            sourceGroup.add(button);
            sourceRow.add(button);
        }
        topPanel.add(sourceRow);

        JPanel analysisRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        analysisRow.add(new JLabel("Analysis:"));
        ButtonGroup analysisGroup = new ButtonGroup();
        for (JRadioButton button : new JRadioButton[] {featuresRadio, headingsRadio}) {
            analysisGroup.add(button);
            analysisRow.add(button);
        }
        topPanel.add(analysisRow);

        add(topPanel, BorderLayout.NORTH);

        resultsArea.setEditable(false);
        resultsArea.setLineWrap(true);
        resultsArea.setWrapStyleWord(true);
        JScrollPane resultsScroll = new JScrollPane(resultsArea);
        resultsScroll.setBorder(BorderFactory.createTitledBorder("Results"));

        JScrollPane chartScroll = new JScrollPane(chartPanel);
        chartScroll.getVerticalScrollBar().setUnitIncrement(16);
        chartScroll.setBorder(BorderFactory.createTitledBorder("Visualization"));

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, resultsScroll, chartScroll);
        splitPane.setResizeWeight(0.55);

        add(splitPane, BorderLayout.CENTER);

        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        add(statusLabel, BorderLayout.SOUTH);
    }

    public SourceType getSelectedSourceType() {
        if (paperRadio.isSelected()) return SourceType.PAPER;
        if (combinedRadio.isSelected()) return SourceType.COMBINED;
        return SourceType.WEB;
    }

public AnalysisType getSelectedAnalysisType() {
    return headingsRadio.isSelected() ? AnalysisType.SUB_HEADINGS : AnalysisType.DISTINCTIVE_FEATURES;
}

    public int getSourceCount() {
        return (Integer) sourceCountSpinner.getValue();
    }

    public JTextField getQueryField() {
        return queryField;
    }

    public JButton getSearchButton() {
        return searchButton;
    }

    public JTextArea getResultsArea() {
        return resultsArea;
    }

    public FeatureChartPanel getChartPanel() {
        return chartPanel;
    }

    public JLabel getStatusLabel() {
        return statusLabel;
    }
}
