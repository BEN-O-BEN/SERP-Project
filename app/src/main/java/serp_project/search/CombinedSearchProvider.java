package serp_project.search;

import serp_project.model.SourceResult;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Merges sources from both {@link WebSearchProvider} and
 * {@link ResearchPaperProvider} into one pool for a single analysis run.
 * The two providers are queried concurrently — each already runs its own
 * internal thread pool underneath, so this adds an outer layer of
 * concurrency: two independent fetch pipelines running in parallel, each
 * fanning out to multiple URLs/papers in parallel underneath that.
 */
public class CombinedSearchProvider implements SearchProvider {

    private final SearchProvider webProvider = new WebSearchProvider();
    private final SearchProvider paperProvider = new ResearchPaperProvider();

    @Override
    public List<SourceResult> fetchSources(String query, int limit) throws Exception {

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<List<SourceResult>> webFuture = executor.submit(() -> webProvider.fetchSources(query, limit));
            Future<List<SourceResult>> paperFuture = executor.submit(() -> paperProvider.fetchSources(query, limit));

            List<SourceResult> combined = new ArrayList<>();

            try {
                combined.addAll(webFuture.get());
            } catch (Exception e) {
                System.err.println("[CombinedSearchProvider] web fetch failed: " + e.getMessage());
            }

            try {
                combined.addAll(paperFuture.get());
            } catch (Exception e) {
                System.err.println("[CombinedSearchProvider] paper fetch failed: " + e.getMessage());
            }

            return combined;

        } finally {
            executor.shutdown();
        }
    }
}