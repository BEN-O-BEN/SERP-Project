package serp_project.analysis;

import serp_project.model.FeatureResult;
import serp_project.model.SourceResult;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Combines per-source feature lists into a single ranked list, ordered by
 * the number of distinct sources ("systems") each feature appears in —
 * exactly what the assignment calls "order of numbers of systems having
 * the feature". Matching is case-insensitive so "Real-Time Tracking" and
 * "real-time tracking" from two different sources count as the same
 * feature.
 */
public class FeatureAggregator {

    public List<FeatureResult> aggregate(List<SourceResult> sources) {

        Map<String, FeatureResult> byFeature = new LinkedHashMap<>();

        for (SourceResult source : sources) {
            for (String feature : source.getExtractedFeatures()) {

                String key = feature.toLowerCase();
                FeatureResult featureResult = byFeature.computeIfAbsent(key, k -> new FeatureResult(feature));
                featureResult.addSource(source.getSource());
            }
        }

        List<FeatureResult> ranked = new ArrayList<>(byFeature.values());
        ranked.sort((a, b) -> b.getSystemCount() - a.getSystemCount());

        return ranked;
    }
}
