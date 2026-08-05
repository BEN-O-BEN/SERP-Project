package serp_project.engine;

import serp_project.model.FeatureResult;
import serp_project.model.SourceResult;

import java.util.List;

/**
 * Outcome of one {@link AnalysisEngine#analyze} run: the raw fetched
 * sources, plus the ranked features/headings aggregated from them (empty
 * when the caller only wanted the sources, e.g. "Distinctive Features" mode).
 */
public record AnalysisResult(List<SourceResult> sources, List<FeatureResult> features) {
}
