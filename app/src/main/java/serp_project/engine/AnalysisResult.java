package serp_project.engine;

import serp_project.model.FeatureResult;
import serp_project.model.SourceResult;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Outcome of one {@link AnalysisEngine#analyze} run:
 *
 * <ul>
 *   <li>{@code sources} — the raw fetched sources (rows of the presence matrix);</li>
 *   <li>{@code features} — the ranked-by-system-count summary
 *       ("categorise the features in order of numbers of systems having the
 *       feature");</li>
 *   <li>{@code presenceMatrix} — {@code itemId -> set of feature keys present in
 *       that item}, the raw evidence behind the ranked counts. Keys are the
 *       case-insensitive feature keys; use {@link #features()} for display
 *       labels.</li>
 * </ul>
 */
public record AnalysisResult(List<SourceResult> sources,
                             List<FeatureResult> features,
                             Map<String, Set<String>> presenceMatrix) {

    /** Convenience for the empty / sources-only case. */
    public AnalysisResult(List<SourceResult> sources, List<FeatureResult> features) {
        this(sources, features, Map.of());
    }
}
