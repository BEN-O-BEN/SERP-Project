package serp_project.engine;

import serp_project.analysis.FeatureAggregator;
import serp_project.analysis.FeatureExtractor;
import serp_project.model.FeatureResult;
import serp_project.model.SourceResult;
import serp_project.search.SearchProvider;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * End-to-end pipeline behind both Assignment 1 tasks:
 *
 * <pre>
 *   fetch sources (provider's own thread pool, I/O-bound)
 *         -> extract features per source (this class's thread pool, one task per source)
 *         -> aggregate + rank by number of systems containing each feature
 * </pre>
 *
 * The second thread pool is the part that most directly answers "design and
 * implement a multithreaded program for returning distinctive features":
 * each of the >=10 fetched sources is analyzed concurrently by its own
 * worker instead of one after another in a loop.
 */
public class AnalysisEngine {

    private static final int EXTRACTION_POOL_SIZE = 8;
    private static final int EXTRACTION_TIMEOUT_SECONDS = 15;

    public AnalysisResult analyze(SearchProvider provider,
                                   FeatureExtractor extractor,
                                   String query,
                                   int sourceLimit) throws Exception {

        List<SourceResult> sources = provider.fetchSources(query, sourceLimit);

        if (sources.isEmpty()) {
            return new AnalysisResult(sources, List.of());
        }

        ExecutorService executor = Executors.newFixedThreadPool(Math.min(EXTRACTION_POOL_SIZE, sources.size()));

        try {
            List<Future<?>> futures = new ArrayList<>();

            for (SourceResult source : sources) {
                futures.add(executor.submit(() -> source.setExtractedFeatures(extractor.extract(source))));
            }

            for (Future<?> future : futures) {
                try {
                    future.get(EXTRACTION_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                } catch (Exception e) {
                    System.err.println("[AnalysisEngine] a feature-extraction task failed: " + e.getMessage());
                }
            }

        } finally {
            executor.shutdown();
        }

        List<FeatureResult> ranked = new FeatureAggregator().aggregate(sources);

        return new AnalysisResult(sources, ranked);
    }
}
