package serp_project.analysis;

import org.junit.jupiter.api.Test;
import serp_project.model.SourceResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CrimePaperFeatureExtractorTest {

    private final CrimePaperFeatureExtractor extractor = new CrimePaperFeatureExtractor();

    @Test
    void detectsPresentBinaryFeatures() {
        String content = """
                Abstract
                This study of police crime records uses regression analysis.
                Keywords: crime, policing
                We analysed a dataset of n = 240 cases.
                1. Introduction
                Literature review follows.
                References
                [1] Smith 2020. doi:10.1000/xyz123
                """;
        SourceResult source = new SourceResult("p1", "Crime reporting: a study", content);

        List<String> features = extractor.extract(source);

        assertTrue(features.contains("Has a DOI"));
        assertTrue(features.contains("Title contains a colon"));
        assertTrue(features.contains("Has a structured abstract"));
        assertTrue(features.contains("States a statistical methodology"));
        assertTrue(features.contains("Cites a dataset or corpus"));
        assertTrue(features.contains("Reports sample size / data volume"));
        assertTrue(features.contains("Includes a literature review"));
        assertTrue(features.contains("Has a references section"));
        assertTrue(features.contains("Uses crime-domain terminology"));
    }

    @Test
    void absentFeaturesAreNotEmitted() {
        SourceResult source = new SourceResult("p2", "A plain title", "Just some ordinary prose with no structure.");

        List<String> features = extractor.extract(source);

        assertFalse(features.contains("Has a DOI"));
        assertFalse(features.contains("Title contains a colon"));
        assertFalse(features.contains("Has a structured abstract"));
    }
}
