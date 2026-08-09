package serp_project.gui;

import serp_project.analysis.CrimePaperFeatureExtractor;
import serp_project.analysis.FeatureExtractor;
import serp_project.analysis.HeadingFeatureExtractor;
import serp_project.analysis.KeywordFeatureExtractor;
import serp_project.analysis.NormalizedHeadingExtractor;
import serp_project.engine.AnalysisEngine;
import serp_project.engine.AnalysisListener;
import serp_project.engine.AnalysisResult;
import serp_project.model.FeatureResult;
import serp_project.model.SourceResult;
import serp_project.search.CombinedSearchProvider;
import serp_project.search.ResearchPaperProvider;
import serp_project.search.SearchProvider;
import serp_project.search.WebSearchProvider;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import java.util.stream.Collectors;

/**
 * The full analysis workspace: a two-step <em>Load Dataset → Run Analysis</em>
 * flow wrapped around {@link AnalysisEngine}, built to make the concurrency
 * <strong>visible</strong>.
 *
 * <ul>
 *   <li><b>Load Dataset</b> fetches the sources for the current query on a
 *       {@link SwingWorker} background thread and drops one QUEUED row per
 *       source into the live table.</li>
 *   <li><b>Run Analysis</b> hands those already-loaded sources to
 *       {@link AnalysisEngine#analyzeLoaded}. The engine streams task
 *       start/finish events back through an {@link AnalysisListener}; every
 *       callback here is marshalled onto the Event Dispatch Thread with
 *       {@link SwingUtilities#invokeLater} before it touches any component, so
 *       worker threads never see a Swing object.</li>
 * </ul>
 *
 * <p>The live table's rows are laid out in submission order but turn green in
 * <em>completion</em> order — the "Finished #" column and the interleaved thread
 * names are the at-a-glance evidence that the pool really is running tasks in
 * parallel.
 */
public class AnalysisPanel extends JPanel {

    /** Where sources come from. */
    private enum Source { WEB, PAPERS, COMBINED }

    /** What to extract from each source. */
    private enum Analysis {
        CRIME_FEATURES("Crime-paper features (Part 1)"),
        NORMALIZED_HEADINGS("Sub-headings, normalized (Part 2)"),
        DISTINCTIVE_FEATURES("Distinctive keyword features"),
        SUB_HEADINGS("Raw sub-headings");
        final String label;
        Analysis(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    // --- Controls ---------------------------------------------------------
    private final JTextField queryField = new JTextField(26);
    private final JComboBox<Source> sourceBox = new JComboBox<>(Source.values());
    private final JComboBox<Analysis> analysisBox = new JComboBox<>(Analysis.values());
    private final JSpinner countSpinner = new JSpinner(new SpinnerNumberModel(10, 3, 30, 1));
    private final JSpinner simWorkSpinner = new JSpinner(new SpinnerNumberModel(250, 0, 2000, 50));
    private final JButton loadButton = new JButton("Load Dataset");
    private final JButton runButton = new JButton("Run Analysis");
    private final JProgressBar progressBar = new JProgressBar();

    // --- Live concurrency view -------------------------------------------
    private final LiveTaskTableModel liveModel = new LiveTaskTableModel();
    private final JTable liveTable = new JTable(liveModel);
    private final JTextArea logArea = new JTextArea();

    // --- Results ----------------------------------------------------------
    private final MatrixTableModel matrixModel = new MatrixTableModel();
    private final JTable matrixTable = new JTable(matrixModel);
    private final DefaultTableModel rankedModel = new DefaultTableModel(
            new Object[] {"Rank", "Feature / Sub-heading", "# Systems", "Supporting sources"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable rankedTable = new JTable(rankedModel);
    private final FeatureChartPanel chartPanel = new FeatureChartPanel();

    // --- Status bar -------------------------------------------------------
    private final JLabel statusLabel = new JLabel("Ready. Load a dataset to begin.");

    // --- State ------------------------------------------------------------
    private final AnalysisEngine engine = new AnalysisEngine();
    private List<SourceResult> loadedSources = List.of();
    private long lastSeqMs = 0;
    private long lastConMs = 0;

    public AnalysisPanel() {
        super(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        add(buildToolbar(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        runButton.setEnabled(false); // nothing to run until a dataset is loaded
        loadButton.addActionListener(e -> loadDataset());
        runButton.addActionListener(e -> runAnalysis());
    }

    /**
     * Pre-fill this panel's query, source, and analysis mode — used to seed the
     * two assignment parts (Part 1: crime-paper features; Part 2: normalized
     * sub-headings) with sensible defaults without hardcoding them into the
     * controls themselves.
     */
    void preset(String query, Source source, Analysis analysis) {
        queryField.setText(query);
        sourceBox.setSelectedItem(source);
        analysisBox.setSelectedItem(analysis);
    }

    /** Preset for Assignment Part 1 — distinctive features of crime-reporting papers. */
    static AnalysisPanel forPart1() {
        AnalysisPanel p = new AnalysisPanel();
        p.preset("crime reporting", Source.PAPERS, Analysis.CRIME_FEATURES);
        return p;
    }

    /** Preset for Assignment Part 2 — distinct sub-headings of deep-learning papers. */
    static AnalysisPanel forPart2() {
        AnalysisPanel p = new AnalysisPanel();
        p.preset("deep learning", Source.PAPERS, Analysis.NORMALIZED_HEADINGS);
        return p;
    }

    // ---------------------------------------------------------------------
    // UI construction
    // ---------------------------------------------------------------------

    private JPanel buildToolbar() {
        JPanel bar = new JPanel(new GridBagLayout());
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Dataset & Analysis"),
                BorderFactory.createEmptyBorder(4, 8, 8, 8)));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;

        // Row 0: query + source + count
        c.gridx = 0; c.gridy = 0; bar.add(new JLabel("Query:"), c);
        c.gridx = 1; c.gridwidth = 3; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1;
        bar.add(queryField, c);
        c.gridwidth = 1; c.fill = GridBagConstraints.NONE; c.weightx = 0;
        c.gridx = 4; bar.add(new JLabel("Source:"), c);
        c.gridx = 5; bar.add(sourceBox, c);
        c.gridx = 6; bar.add(new JLabel("Sources:"), c);
        c.gridx = 7; bar.add(countSpinner, c);

        // Row 1: analysis + sim-work + buttons
        c.gridx = 0; c.gridy = 1; bar.add(new JLabel("Analysis:"), c);
        c.gridx = 1; bar.add(analysisBox, c);
        c.gridx = 2; bar.add(simWorkLabel(), c);
        c.gridx = 3; bar.add(simWorkSpinner, c);
        c.gridx = 5; bar.add(loadButton, c);
        c.gridx = 6; c.gridwidth = 2; c.fill = GridBagConstraints.HORIZONTAL;
        bar.add(runButton, c);
        c.gridwidth = 1; c.fill = GridBagConstraints.NONE;

        // Row 2: progress bar spans the width
        c.gridx = 0; c.gridy = 2; c.gridwidth = 8; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1;
        progressBar.setStringPainted(true);
        progressBar.setString("idle");
        bar.add(progressBar, c);

        analysisBox.setSelectedItem(Analysis.CRIME_FEATURES);
        simWorkSpinner.setToolTipText("Simulated work per item, applied equally to BOTH the sequential and "
                + "concurrent passes. Extraction on in-memory text is near-instant; this makes the thread "
                + "interleaving observable and the speed-up measurable. It changes only timing, never results.");
        return bar;
    }

    private JLabel simWorkLabel() {
        JLabel l = new JLabel("Sim work/item (ms):");
        l.setToolTipText(simWorkSpinner.getToolTipText());
        return l;
    }

    private Component buildCenter() {
        // Live table + log stacked in a resizable vertical split (top half of the window)
        configureLiveTable();
        JScrollPane liveScroll = new JScrollPane(liveTable);
        liveScroll.setBorder(BorderFactory.createTitledBorder("Live concurrency — worker threads (completion order)"));
        // Tall enough to show a full run's rows without scrolling, so the
        // Processing/Done interleaving is visible at a glance.
        liveScroll.setPreferredSize(new Dimension(760, 300));

        logArea.setEditable(false);
        logArea.setFont(UiTheme.MONO_FONT);
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(BorderFactory.createTitledBorder("Event log"));
        logScroll.setPreferredSize(new Dimension(760, 130));

        javax.swing.JSplitPane liveSplit = new javax.swing.JSplitPane(
                javax.swing.JSplitPane.VERTICAL_SPLIT, liveScroll, logScroll);
        liveSplit.setResizeWeight(0.72);

        // Results tabs (bottom half)
        JTabbedPane resultsTabs = new JTabbedPane();
        resultsTabs.addTab("Presence Matrix", buildMatrixTab());
        resultsTabs.addTab("Ranked Summary", buildRankedTab());
        resultsTabs.addTab("Visualization", new JScrollPane(chartPanel));

        javax.swing.JSplitPane outer = new javax.swing.JSplitPane(
                javax.swing.JSplitPane.VERTICAL_SPLIT, liveSplit, resultsTabs);
        outer.setResizeWeight(0.6);
        return outer;
    }

    private void configureLiveTable() {
        liveTable.setRowHeight(24);
        liveTable.setFillsViewportHeight(true);
        liveTable.setShowGrid(true);
        liveTable.setGridColor(UiTheme.GRID);
        liveTable.getTableHeader().setReorderingAllowed(false);
        StatusCellRenderer renderer = new StatusCellRenderer();
        for (int i = 0; i < liveTable.getColumnCount(); i++) {
            liveTable.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }
        // Column sizing: give the Item column the lion's share
        liveTable.getColumnModel().getColumn(0).setPreferredWidth(360); // Item
        liveTable.getColumnModel().getColumn(1).setPreferredWidth(130); // Thread
        liveTable.getColumnModel().getColumn(2).setPreferredWidth(90);  // Status
        liveTable.getColumnModel().getColumn(3).setPreferredWidth(80);  // Time
        liveTable.getColumnModel().getColumn(4).setPreferredWidth(80);  // Finished #
    }

    private Component buildMatrixTab() {
        matrixTable.setRowHeight(22);
        matrixTable.setDefaultRenderer(Object.class, new PresenceCellRenderer());
        matrixTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        matrixTable.getTableHeader().setReorderingAllowed(false);
        JTableHeader header = matrixTable.getTableHeader();
        header.setFont(UiTheme.SECTION_FONT);
        return new JScrollPane(matrixTable);
    }

    private Component buildRankedTab() {
        rankedTable.setRowHeight(22);
        rankedTable.getTableHeader().setReorderingAllowed(false);
        rankedTable.getTableHeader().setFont(UiTheme.SECTION_FONT);
        rankedTable.getColumnModel().getColumn(0).setPreferredWidth(50);
        rankedTable.getColumnModel().getColumn(1).setPreferredWidth(280);
        rankedTable.getColumnModel().getColumn(2).setPreferredWidth(80);
        rankedTable.getColumnModel().getColumn(3).setPreferredWidth(320);
        return new JScrollPane(rankedTable);
    }

    private JPanel buildStatusBar() {
        JPanel south = new JPanel(new BorderLayout());
        south.setBorder(BorderFactory.createEmptyBorder(6, 4, 2, 4));
        statusLabel.setFont(UiTheme.STATUS_FONT);
        south.add(statusLabel, BorderLayout.WEST);
        return south;
    }

    // ---------------------------------------------------------------------
    // Step 1: Load dataset (fetch sources on a background thread)
    // ---------------------------------------------------------------------

    private void loadDataset() {
        String query = queryField.getText().trim();
        if (query.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Enter a search query first.");
            return;
        }

        Source source = (Source) sourceBox.getSelectedItem();
        int count = (Integer) countSpinner.getValue();

        setBusy(true);
        progressBar.setIndeterminate(true);
        progressBar.setString("fetching sources…");
        statusLabel.setText("Loading dataset for \"" + query + "\"…");
        log("── Loading dataset: \"" + query + "\" (" + source + ", up to " + count + " sources) ──");

        new SwingWorker<List<SourceResult>, Void>() {
            @Override
            protected List<SourceResult> doInBackground() throws Exception {
                return resolveProvider(source).fetchSources(query, count);
            }

            @Override
            protected void done() {
                progressBar.setIndeterminate(false);
                try {
                    applyLoadedSources(get(), query);
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    progressBar.setString("error");
                    statusLabel.setText("Load failed: " + cause.getMessage());
                    log("ERROR while loading: " + cause.getMessage());
                    runButton.setEnabled(false);
                } finally {
                    setBusy(false);
                }
            }
        }.execute();
    }

    /**
     * Apply a freshly loaded batch of sources to the UI: seed the live table
     * with QUEUED rows, clear stale results, wire up the progress bar, and
     * enable Run. Must be called on the EDT. Shared by the network load path
     * and {@link #injectDatasetForTesting}.
     */
    private void applyLoadedSources(List<SourceResult> sources, String query) {
        loadedSources = sources;
        liveModel.setItems(sources);
        matrixModel.clear();
        rankedModel.setRowCount(0);
        chartPanel.setData("", List.of());

        if (sources.isEmpty()) {
            progressBar.setString("no sources");
            statusLabel.setText("No sources found for \"" + query + "\". Try another query or source.");
            log("No sources returned.");
            runButton.setEnabled(false);
        } else {
            progressBar.setMaximum(sources.size());
            progressBar.setValue(0);
            progressBar.setString("0 / " + sources.size() + " processed");
            statusLabel.setText(sources.size() + " source(s) loaded. Ready to run analysis.");
            log("Loaded " + sources.size() + " source(s). Rows queued — press Run Analysis.");
            runButton.setEnabled(true);
        }
    }

    // --- Visible-for-testing seams ---------------------------------------
    // Small package-private hooks that let the headless capture/GUI tests drive
    // the real panel offline (no network), exercising the exact live table,
    // models, and renderers the user sees. Not used by production code paths.

    /** Seed the panel with an in-memory dataset, bypassing the network fetch. EDT-only. */
    void injectDatasetForTesting(List<SourceResult> sources) {
        applyLoadedSources(sources, "TEST");
    }

    /** Set the simulated per-item work and kick off a run, as if Run were clicked. EDT-only. */
    void startRunForTesting(int simWorkMs) {
        simWorkSpinner.setValue(simWorkMs);
        runAnalysis();
    }

    /** Expose the live-table model so a test can watch row statuses flip. */
    LiveTaskTableModel liveModelForTesting() {
        return liveModel;
    }

    // ---------------------------------------------------------------------
    // Step 2: Run analysis (engine streams progress back via the listener)
    // ---------------------------------------------------------------------

    private void runAnalysis() {
        if (loadedSources.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Load a dataset first.");
            return;
        }

        Analysis analysis = (Analysis) analysisBox.getSelectedItem();
        int simWorkMs = (Integer) simWorkSpinner.getValue();
        FeatureExtractor extractor = resolveExtractor(analysis);

        setBusy(true);
        liveModel.resetStatuses();
        progressBar.setValue(0);
        progressBar.setString("0 / " + loadedSources.size() + " processed");
        statusLabel.setText("Running analysis…");
        log("");
        log("── Run: " + analysis + "  (sim work " + simWorkMs + " ms/item, pool of 4) ──");

        // EDT-marshalling adapter: EVERY callback below hops onto the EDT before
        // touching a Swing component. Worker threads never see a component.
        AnalysisListener listener = new AnalysisListener() {
            @Override
            public void onBatchStarted(List<SourceResult> sources, boolean sequential, int sim) {
                SwingUtilities.invokeLater(() -> {
                    if (sequential) {
                        log("Sequential baseline pass over " + sources.size() + " item(s)…");
                    } else {
                        log("Concurrent pass — submitting " + sources.size() + " task(s) to the pool:");
                        liveModel.resetStatuses();
                        progressBar.setValue(0);
                        progressBar.setString("0 / " + sources.size() + " processed");
                    }
                });
            }

            @Override
            public void onItemStarted(String itemId, String title, String threadName) {
                SwingUtilities.invokeLater(() -> {
                    liveModel.markProcessing(itemId, threadName);
                    log(String.format("  [%s] ▶ start  %s", threadName, shorten(title)));
                });
            }

            @Override
            public void onItemFinished(String itemId, String threadName, long elapsedMs) {
                SwingUtilities.invokeLater(() -> {
                    liveModel.markDone(itemId, threadName, elapsedMs);
                    int done = progressBar.getValue() + 1;
                    progressBar.setValue(done);
                    progressBar.setString(done + " / " + progressBar.getMaximum() + " processed");
                    log(String.format("  [%s] ✔ done   %s  (%d ms)", threadName, shorten(itemId), elapsedMs));
                });
            }

            @Override
            public void onSequentialDone(AnalysisResult result, long elapsedMs) {
                SwingUtilities.invokeLater(() -> {
                    lastSeqMs = elapsedMs;
                    log("Sequential pass finished in " + elapsedMs + " ms.");
                });
            }

            @Override
            public void onConcurrentDone(AnalysisResult result, long elapsedMs) {
                SwingUtilities.invokeLater(() -> {
                    lastConMs = elapsedMs;
                    log("Concurrent pass finished in " + elapsedMs + " ms.");
                });
            }
        };

        new SwingWorker<AnalysisResult, Void>() {
            @Override
            protected AnalysisResult doInBackground() throws Exception {
                return engine.analyzeLoaded(loadedSources, extractor, listener, simWorkMs);
            }

            @Override
            protected void done() {
                try {
                    AnalysisResult result = get();
                    renderResults(result);
                    updateTimingStatus();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    statusLabel.setText("Analysis failed: " + cause.getMessage());
                    log("ERROR during analysis: " + cause.getMessage());
                } finally {
                    setBusy(false);
                }
            }
        }.execute();
    }

    // ---------------------------------------------------------------------
    // Rendering final results
    // ---------------------------------------------------------------------

    private void renderResults(AnalysisResult result) {
        matrixModel.setData(result.sources(), result.features(), result.presenceMatrix());
        matrixTable.setDefaultRenderer(Object.class, new PresenceCellRenderer());
        sizeMatrixColumns();

        rankedModel.setRowCount(0);
        int rank = 1;
        for (FeatureResult f : result.features()) {
            String supporting = String.join(", ", f.getSupportingSources());
            if (supporting.length() > 80) supporting = supporting.substring(0, 78) + "…";
            rankedModel.addRow(new Object[] {rank++, f.getFeature(), f.getSystemCount(), supporting});
        }

        List<java.util.Map.Entry<String, Integer>> chartData = result.features().stream()
                .limit(12)
                .map(f -> (java.util.Map.Entry<String, Integer>)
                        new java.util.AbstractMap.SimpleEntry<>(f.getFeature(), f.getSystemCount()))
                .collect(Collectors.toList());
        chartPanel.setData("Ranked by number of systems", chartData);
    }

    private void sizeMatrixColumns() {
        if (matrixModel.getColumnCount() == 0) return;
        matrixTable.getColumnModel().getColumn(0).setPreferredWidth(320); // Item
        for (int i = 1; i < matrixModel.getColumnCount(); i++) {
            matrixTable.getColumnModel().getColumn(i).setPreferredWidth(70);
        }
    }

    private void updateTimingStatus() {
        String speed;
        if (lastConMs > 0) {
            double x = lastSeqMs / (double) lastConMs;
            speed = String.format("  ·  speed-up %.2f×", x);
        } else {
            speed = "";
        }
        statusLabel.setText(String.format(
                "Done.  Sequential %d ms   |   Concurrent %d ms%s   (pool of 4)",
                lastSeqMs, lastConMs, speed));
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private void setBusy(boolean busy) {
        loadButton.setEnabled(!busy);
        // Run stays disabled while busy, and only re-enables if a dataset is loaded
        runButton.setEnabled(!busy && !loadedSources.isEmpty());
        queryField.setEnabled(!busy);
        sourceBox.setEnabled(!busy);
        analysisBox.setEnabled(!busy);
        countSpinner.setEnabled(!busy);
        simWorkSpinner.setEnabled(!busy);
    }

    private void log(String line) {
        logArea.append(line + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength()); // auto-scroll
    }

    private static String shorten(String s) {
        if (s == null) return "";
        return s.length() > 54 ? s.substring(0, 52) + "…" : s;
    }

    private SearchProvider resolveProvider(Source source) {
        return switch (source) {
            case WEB -> new WebSearchProvider();
            case PAPERS -> new ResearchPaperProvider();
            case COMBINED -> new CombinedSearchProvider();
        };
    }

    private FeatureExtractor resolveExtractor(Analysis analysis) {
        return switch (analysis) {
            case CRIME_FEATURES -> new CrimePaperFeatureExtractor();
            case NORMALIZED_HEADINGS -> new NormalizedHeadingExtractor();
            case DISTINCTIVE_FEATURES -> new KeywordFeatureExtractor();
            case SUB_HEADINGS -> new HeadingFeatureExtractor();
        };
    }
}
