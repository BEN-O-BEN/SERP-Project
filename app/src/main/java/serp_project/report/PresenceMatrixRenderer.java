package serp_project.report;

import serp_project.engine.AnalysisResult;
import serp_project.model.FeatureResult;
import serp_project.model.SourceResult;

import java.util.List;
import java.util.Set;

/**
 * Renders the two outputs Assignment 1 Section 3 requires from a completed
 * {@link AnalysisResult}:
 *
 * <ol>
 *   <li>a <strong>presence matrix</strong> — one row per source, one column
 *       per feature/sub-heading, an "X" where that source contains that
 *       feature (the evidence behind the counts); and</li>
 *   <li>a <strong>ranked summary</strong> — feature, count of systems,
 *       sorted descending (derived from the matrix).</li>
 * </ol>
 *
 * Both a plain-text console form and a CSV form are produced. The CSV opens
 * directly in Excel/Sheets for a quick conditional-formatting heatmap.
 */
public final class PresenceMatrixRenderer {

    private PresenceMatrixRenderer() {
    }

    /** Human-readable presence matrix + ranked summary for the console. */
    public static String toConsole(AnalysisResult result) {

        List<FeatureResult> features = result.features();
        if (features.isEmpty()) {
            return "(no features extracted — nothing to tabulate)";
        }

        // Columns are the ranked features (most systems first); short numeric header ids keep the table narrow.
        List<String> featureLabels = features.stream().map(FeatureResult::getFeature).toList();

        StringBuilder sb = new StringBuilder();

        sb.append("PRESENCE MATRIX  (rows = sources, columns = features F1..Fn)\n");
        sb.append("=".repeat(60)).append('\n');

        int idWidth = Math.max("Source".length(), longestSourceLabel(result.sources()));

        // Header row: Source | F1 F2 F3 ...
        sb.append(pad("Source", idWidth)).append(" | ");
        for (int i = 1; i <= featureLabels.size(); i++) {
            sb.append(pad("F" + i, 4));
        }
        sb.append('\n');
        sb.append("-".repeat(idWidth + 3 + featureLabels.size() * 4)).append('\n');

        // One row per source, in the order they were fetched.
        for (SourceResult source : result.sources()) {
            Set<String> present = result.presenceMatrix().getOrDefault(source.getSource(), Set.of());
            sb.append(pad(shortLabel(source.getTitle(), idWidth), idWidth)).append(" | ");
            for (FeatureResult f : features) {
                boolean here = present.contains(f.getFeature().toLowerCase());
                sb.append(pad(here ? "X" : "·", 4));
            }
            sb.append('\n');
        }

        // Column legend.
        sb.append('\n').append("Feature legend:\n");
        int col = 1;
        for (String label : featureLabels) {
            sb.append("  F").append(col++).append(" = ").append(label).append('\n');
        }

        // Ranked summary.
        sb.append('\n').append("RANKED SUMMARY  (feature — number of systems, descending)\n");
        sb.append("=".repeat(60)).append('\n');
        int rank = 1;
        for (FeatureResult f : features) {
            sb.append(String.format("%2d. %-40s %d%n", rank++, f.getFeature(), f.getSystemCount()));
        }

        return sb.toString();
    }

    /** CSV: first block is the matrix, blank line, then the ranked summary. */
    public static String toCsv(AnalysisResult result) {

        List<FeatureResult> features = result.features();
        StringBuilder sb = new StringBuilder();

        // Matrix header.
        sb.append("Source");
        for (FeatureResult f : features) {
            sb.append(',').append(csv(f.getFeature()));
        }
        sb.append('\n');

        for (SourceResult source : result.sources()) {
            Set<String> present = result.presenceMatrix().getOrDefault(source.getSource(), Set.of());
            sb.append(csv(source.getTitle()));
            for (FeatureResult f : features) {
                sb.append(',').append(present.contains(f.getFeature().toLowerCase()) ? "1" : "0");
            }
            sb.append('\n');
        }

        // Ranked summary.
        sb.append('\n').append("Feature,SystemCount\n");
        for (FeatureResult f : features) {
            sb.append(csv(f.getFeature())).append(',').append(f.getSystemCount()).append('\n');
        }

        return sb.toString();
    }

    private static int longestSourceLabel(List<SourceResult> sources) {
        int max = 0;
        for (SourceResult s : sources) {
            max = Math.max(max, Math.min(s.getTitle().length(), 40));
        }
        return Math.max(max, 6);
    }

    private static String shortLabel(String text, int width) {
        if (text == null) {
            return "";
        }
        return text.length() > width ? text.substring(0, width - 1) + "…" : text;
    }

    private static String pad(String s, int width) {
        if (s.length() >= width) {
            return s;
        }
        return s + " ".repeat(width - s.length());
    }

    private static String csv(String s) {
        if (s == null) {
            return "";
        }
        String escaped = s.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }
}
