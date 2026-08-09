package serp_project.report;

import org.junit.jupiter.api.Test;
import serp_project.engine.AnalysisResult;
import serp_project.model.FeatureResult;
import serp_project.model.SourceResult;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PresenceMatrixRendererTest {

    private AnalysisResult sample() {
        SourceResult a = new SourceResult("src-a", "Paper A", "");
        SourceResult b = new SourceResult("src-b", "Paper B", "");

        FeatureResult gps = new FeatureResult("GPS Tracking");
        gps.addSource("src-a");
        gps.addSource("src-b");
        FeatureResult sos = new FeatureResult("SOS Button");
        sos.addSource("src-a");

        Map<String, Set<String>> matrix = Map.of(
                "src-a", Set.of("gps tracking", "sos button"),
                "src-b", Set.of("gps tracking"));

        return new AnalysisResult(List.of(a, b), List.of(gps, sos), matrix);
    }

    @Test
    void consoleShowsMatrixMarksAndRankedCounts() {
        String out = PresenceMatrixRenderer.toConsole(sample());

        assertTrue(out.contains("PRESENCE MATRIX"), "should have a matrix section");
        assertTrue(out.contains("RANKED SUMMARY"), "should have a ranked summary section");
        assertTrue(out.contains("GPS Tracking"), "should list the feature label");
        assertTrue(out.contains("X"), "should mark presence with X");
    }

    @Test
    void csvHasBinaryPresenceAndCounts() {
        String csv = PresenceMatrixRenderer.toCsv(sample());

        // src-a has both features -> 1,1 ; src-b has only GPS -> 1,0
        assertTrue(csv.contains("\"Paper A\",1,1"), "src-a row should be 1,1");
        assertTrue(csv.contains("\"Paper B\",1,0"), "src-b row should be 1,0");
        assertTrue(csv.contains("\"GPS Tracking\",2"), "ranked summary should show count 2");
    }
}
