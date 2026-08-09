package serp_project.analysis;

import org.junit.jupiter.api.Test;
import serp_project.model.SourceResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class NormalizedHeadingExtractorTest {

    private final NormalizedHeadingExtractor extractor = new NormalizedHeadingExtractor();

    @Test
    void mapsSynonymsOntoCanonicalVocabulary() {
        String content = """
                Abstract
                1. Introduction
                2. Related Literature
                3. Proposed Method
                4. Experimental Results
                5. Conclusions
                References
                """;
        SourceResult source = new SourceResult("p1", "DL paper", content);

        List<String> headings = extractor.extract(source);

        assertTrue(headings.contains("Abstract"));
        assertTrue(headings.contains("Introduction"));
        assertTrue(headings.contains("Related Work"), "'Related Literature' should map to Related Work");
        assertTrue(headings.contains("Methodology"), "'Proposed Method' should map to Methodology");
        assertTrue(headings.contains("Results"), "'Experimental Results' should map to Results");
        assertTrue(headings.contains("Conclusion"), "'Conclusions' should map to Conclusion");
        assertTrue(headings.contains("References"));
    }

    @Test
    void unknownHeadingGoesToOtherBucketNotDropped() {
        String content = """
                Abstract
                Acknowledgements
                """;
        SourceResult source = new SourceResult("p2", "DL paper", content);

        List<String> headings = extractor.extract(source);

        assertTrue(headings.contains("Other / Uncategorized"),
                "unmatched heading should be bucketed, not silently dropped");
    }
}
