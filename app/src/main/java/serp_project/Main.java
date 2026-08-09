package serp_project;

import serp_project.analysis.KeywordFeatureExtractor;
import serp_project.engine.AnalysisEngine;
import serp_project.engine.AnalysisResult;
import serp_project.report.PresenceMatrixRenderer;
import serp_project.search.WebSearchProvider;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Small command-line smoke test — lets you sanity-check the fetch/analysis
 * pipeline from a terminal before touching the GUI. NOT the application's
 * entry point (see {@link serp_project.gui.MainApp} for that); handy while
 * debugging network or API-key issues in isolation.
 *
 * Usage (uses "deep learning" if no argument is given):
 *   ./gradlew run -PmainClass=serp_project.Main --args="crime reporting app"
 */
public class Main {

    public static void main(String[] args) throws Exception {

        String query = args.length > 0 ? String.join(" ", args) : "deep learning";

        AnalysisEngine engine = new AnalysisEngine();

        AnalysisResult result = engine.analyze(
                new WebSearchProvider(),
                new KeywordFeatureExtractor(),
                query,
                10
        );

        System.out.println("\nSources fetched: " + result.sources().size() + "\n");

        // Required Section 3 output: presence matrix + ranked-by-count summary.
        System.out.println(PresenceMatrixRenderer.toConsole(result));

        // Nice-to-have: CSV export openable in Excel for a quick heatmap.
        Path csv = Path.of("presence-matrix.csv");
        Files.writeString(csv, PresenceMatrixRenderer.toCsv(result));
        System.out.println("\nCSV written to: " + csv.toAbsolutePath());
    }
}
