package serp_project.analysis;

import serp_project.model.SourceResult;

import java.util.List;

/**
 * Strategy for pulling candidate "features" (phrases, headings, etc.) out
 * of a single source's text. Implementations run inside worker threads
 * submitted by {@link serp_project.engine.AnalysisEngine}, so they must be
 * stateless and thread-safe — no shared mutable fields.
 */
public interface FeatureExtractor {

    List<String> extract(SourceResult source);
}
