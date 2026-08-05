package serp_project.gui;

import serp_project.analysis.FeatureExtractor;
import serp_project.analysis.HeadingFeatureExtractor;
import serp_project.analysis.KeywordFeatureExtractor;
import serp_project.engine.AnalysisEngine;
import serp_project.engine.AnalysisResult;
import serp_project.model.FeatureResult;
import serp_project.model.SourceResult;
import serp_project.search.ResearchPaperProvider;
import serp_project.search.CombinedSearchProvider;
import serp_project.search.SearchProvider;
import serp_project.search.WebSearchProvider;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import java.util.AbstractMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Wires the GUI to {@link AnalysisEngine}. All network/CPU work runs on a
 * {@link SwingWorker} background thread — the two-stage thread pools inside
 * the providers and the engine run underneath that, so the Swing Event
 * Dispatch Thread is never blocked while a search is in flight.
 */
public class SearchController {

    private final MainFrame frame;

    public SearchController(MainFrame frame) {
        this.frame = frame;
        frame.getSearchButton().addActionListener(e -> runSearch());
        frame.getQueryField().addActionListener(e -> runSearch());
    }

    private void runSearch() {

        String query = frame.getQueryField().getText().trim();

        if (query.isEmpty()) {
            JOptionPane.showMessageDialog(frame, "Enter a search query first.");
            return;
        }

        MainFrame.SourceType sourceType = frame.getSelectedSourceType();
        MainFrame.AnalysisType analysisType = frame.getSelectedAnalysisType();
        int sourceCount = frame.getSourceCount();

        frame.getResultsArea().setText("Searching \"" + query + "\" ...\n");
        frame.getChartPanel().setData("", List.of());
        frame.getStatusLabel().setText("Working...");
        frame.getSearchButton().setEnabled(false);

        new SwingWorker<AnalysisResult, Void>() {

            @Override
            protected AnalysisResult doInBackground() throws Exception {

                SearchProvider provider = resolveProvider(sourceType);

                FeatureExtractor extractor = resolveExtractor(analysisType);
                return new AnalysisEngine().analyze(provider, extractor, query, sourceCount);
            }

            @Override
            protected void done() {
                frame.getSearchButton().setEnabled(true);

                try {
                    AnalysisResult result = get();
                    frame.getStatusLabel().setText(
                            result.sources().size() + " source(s) fetched for \"" + query + "\".");
                    render(result, query, analysisType);
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    frame.getStatusLabel().setText("Error.");
                    frame.getResultsArea().setText("Error: " + cause.getMessage());
                }
            }

        }.execute();
    }

    private SearchProvider resolveProvider(MainFrame.SourceType type) {
        return switch (type) {
            case WEB -> new WebSearchProvider();
            case PAPER -> new ResearchPaperProvider();
            case COMBINED -> new CombinedSearchProvider();
        };
    }

    private FeatureExtractor resolveExtractor(MainFrame.AnalysisType type) {
        return switch (type) {
            case DISTINCTIVE_FEATURES -> new KeywordFeatureExtractor();
            case SUB_HEADINGS -> new HeadingFeatureExtractor();
        };
    }

    private void render(AnalysisResult result, String query, MainFrame.AnalysisType analysisType) {

        List<SourceResult> sources = result.sources();

        if (sources.isEmpty()) {
            frame.getResultsArea().setText(
                    "No sources found for \"" + query + "\". Try a different query or source type.");
            frame.getChartPanel().setData("", List.of());
            return;
        }

        renderFeatures(result.features(), analysisType);

    }

    private void renderFeatures(List<FeatureResult> features, MainFrame.AnalysisType analysisType) {

        String noun = analysisType == MainFrame.AnalysisType.SUB_HEADINGS ? "sub-heading" : "feature";

        if (features.isEmpty()) {
            frame.getResultsArea().setText(
                    "No " + noun + "s could be extracted from the fetched sources.\n"
                            + "(Web pages rarely retain heading structure — try Research Papers as "
                            + "the source, especially for sub-heading analysis.)");
            frame.getChartPanel().setData("", List.of());
            return;
        }

        StringBuilder sb = new StringBuilder();
        int rank = 1;
        for (FeatureResult f : features) {
            sb.append(rank++).append(". ").append(f.getFeature())
              .append("  —  present in ").append(f.getSystemCount()).append(" source(s)\n");
            for (String src : f.getSupportingSources()) {
                sb.append("     • ").append(src).append("\n");
            }
            sb.append("\n");
        }

        frame.getResultsArea().setText(sb.toString());

        List<Map.Entry<String, Integer>> chartData = features.stream()
                .limit(10)
                .map(f -> (Map.Entry<String, Integer>) new AbstractMap.SimpleEntry<>(
                        f.getFeature(), f.getSystemCount()))
                .collect(Collectors.toList());

        String title = (analysisType == MainFrame.AnalysisType.SUB_HEADINGS)
                ? "Sub-headings by number of systems"
                : "Distinctive features by number of systems";

        frame.getChartPanel().setData(title, chartData);
    }

    private String shortLabel(String text) {
        if (text == null) {
            return "";
        }
        return text.length() > 40 ? text.substring(0, 38) + "..." : text;
    }
}
