package serp_project.analysis;

import org.junit.jupiter.api.Test;
import serp_project.model.SourceResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class KeywordFeatureExtractorTest {

    @Test
    void repeatedPhraseIsExtractedAsFeature() {

        String content = "The app uses real time tracking. Real time tracking alerts the "
                + "nearest patrol unit. Users rely on real time tracking during emergencies.";

        SourceResult source = new SourceResult("test-source", content);

        List<String> features = new KeywordFeatureExtractor().extract(source);

        boolean found = features.stream()
                .anyMatch(f -> f.equalsIgnoreCase("Real Time"));

        assertTrue(found, "Expected a repeated phrase like 'Real Time' to be extracted, got: " + features);
    }

    @Test
    void blankContentReturnsNoFeatures() {
        SourceResult source = new SourceResult("empty-source", "");
        assertTrue(new KeywordFeatureExtractor().extract(source).isEmpty());
    }
}
