package serp_project.search;

import serp_project.fetch.WebFetcherTask;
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
 * "Normal search": gets a page of URLs for the query from Serper.dev, then
 * downloads all of them concurrently. A slow or unreachable page can no
 * longer stall the rest of the batch — each fetch has its own timeout and a
 * single failure is logged and skipped rather than aborting the whole run.
 */
public class WebSearchProvider implements SearchProvider {

    private static final int THREAD_POOL_SIZE = 8;
    private static final int FETCH_TIMEOUT_SECONDS = 15;

    @Override
    public List<SourceResult> fetchSources(String query, int limit) throws Exception {

        List<String> urls = SerperClient.searchUrls(query, limit);

        if (urls.isEmpty()) {
            return List.of();
        }

        ExecutorService executor = Executors.newFixedThreadPool(Math.min(THREAD_POOL_SIZE, urls.size()));

        try {
            List<Future<SourceResult>> futures = new ArrayList<>();

            for (String url : urls) {
                futures.add(executor.submit(new WebFetcherTask(url)));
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
                    System.err.println("[WebSearchProvider] a source fetch failed or timed out: " + e.getMessage());
                }
            }

            return results;

        } finally {
            executor.shutdown();
        }
    }
}
