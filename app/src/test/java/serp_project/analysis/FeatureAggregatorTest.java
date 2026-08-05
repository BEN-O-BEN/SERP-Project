package serp_project.analysis;

import org.junit.jupiter.api.Test;
import serp_project.model.FeatureResult;
import serp_project.model.SourceResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FeatureAggregatorTest {

    @Test
    void featuresAreRankedByDistinctSourceCount() {

        SourceResult sourceA = new SourceResult("source-a", "content a");
        sourceA.setExtractedFeatures(List.of("GPS Tracking", "SOS Button"));

        SourceResult sourceB = new SourceResult("source-b", "content b");
        sourceB.setExtractedFeatures(List.of("GPS Tracking"));

        SourceResult sourceC = new SourceResult("source-c", "content c");
        sourceC.setExtractedFeatures(List.of("GPS Tracking", "SOS Button", "Panic Alert"));

        List<FeatureResult> ranked = new FeatureAggregator().aggregate(List.of(sourceA, sourceB, sourceC));

        assertEquals("GPS Tracking", ranked.get(0).getFeature());
        assertEquals(3, ranked.get(0).getSystemCount());

        assertEquals(2, ranked.get(1).getSystemCount());
    }

    @Test
    void caseInsensitiveDuplicatesAreMerged() {

        SourceResult sourceA = new SourceResult("source-a", "content a");
        sourceA.setExtractedFeatures(List.of("Real Time Tracking"));

        SourceResult sourceB = new SourceResult("source-b", "content b");
        sourceB.setExtractedFeatures(List.of("real time tracking"));

        List<FeatureResult> ranked = new FeatureAggregator().aggregate(List.of(sourceA, sourceB));

        assertEquals(1, ranked.size());
        assertEquals(2, ranked.get(0).getSystemCount());
    }
}
