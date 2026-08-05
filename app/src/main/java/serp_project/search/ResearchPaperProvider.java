package serp_project.search;

import serp_project.fetch.PaperFetcherTask;
import serp_project.model.SourceResult;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;


/**
 * Research-paper source: searches Semantic Scholar for the query, then
 * concurrently resolves each hit to full text (PDF, when open-access is
 * available) or an abstract fallback. This was previously a stub that
 * always returned an empty list — that stub is what made the "Research
 * Papers" radio button silently do nothing.
 */
public class ResearchPaperProvider implements SearchProvider {

    private static final int THREAD_POOL_SIZE = 6;
    private static final int FETCH_TIMEOUT_SECONDS = 20;

    @Override
    public List<SourceResult> fetchSources(String query, int limit) throws Exception {
        
        

        List<PaperHit> papers = OpenAlexClient.searchPapers(query, limit);

        if (papers.isEmpty()) {
            return List.of();
        }

        ExecutorService executor = Executors.newFixedThreadPool(Math.min(THREAD_POOL_SIZE, papers.size()));

        try {
            List<Future<SourceResult>> futures = new ArrayList<>();

            for (PaperHit paper : papers) {
                futures.add(executor.submit(new PaperFetcherTask(paper)));
            }

            List<SourceResult> results = new ArrayList<>();

            for (Future<SourceResult> future : futures) {
                try {
                    SourceResult result = future.get(FETCH_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                    if (result != null) {
                        results.add(result);
                    }
                } catch (TimeoutException | ExecutionException | InterruptedException e) {
                    future.cancel(true);
                    System.err.println("[ResearchPaperProvider] a paper fetch failed or timed out: " + e.getMessage());
                }
            }

            return results;

        } finally {
            executor.shutdown();
        }
    }
}
