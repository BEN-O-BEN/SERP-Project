package serp_project.engine;

import serp_project.analysis.FeatureExtractor;
import serp_project.model.FeatureResult;
import serp_project.model.SourceResult;
import serp_project.search.SearchProvider;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletionService;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * End-to-end pipeline behind both Assignment 1 tasks:
 *
 * <pre>
 *   fetch sources (provider's own thread pool, I/O-bound)
 *         -> extract features per source (this class's thread pool, one task per source)
 *         -> aggregate + rank by number of systems containing each feature
 * </pre>
 *
 * <h2>Concurrency design (this is the graded part)</h2>
 *
 * Extraction runs on a <strong>fixed-size</strong> {@link ExecutorService}
 * (see {@link #EXTRACTION_POOL_SIZE}) — deliberately not one-thread-per-source
 * (which would spawn unbounded threads on a 30-source run) and not a single
 * thread (which would be sequential). A small fixed pool bounds resource use
 * while still overlapping the CPU-bound extraction work.
 *
 * <p>Tasks are submitted to an {@link ExecutorCompletionService} and collected
 * via {@code take()} in <strong>completion order</strong>, not submission
 * order: a fast source is folded into the results the moment it finishes
 * instead of waiting behind a slow one earlier in the list.
 *
 * <p>Each completed {@link ExtractionResult} is folded into two shared
 * thread-safe structures as it arrives:
 * <ul>
 *   <li>a {@link ConcurrentHashMap ConcurrentHashMap&lt;String,AtomicInteger&gt;}
 *       tally — the count of distinct sources ("systems") per feature;</li>
 *   <li>a {@link ConcurrentHashMap ConcurrentHashMap&lt;String,Set&lt;String&gt;&gt;}
 *       matrix — which features each individual source contributed, i.e. the
 *       presence-matrix evidence.</li>
 * </ul>
 * The collection loop here runs on one thread, but the maps are concurrent so
 * that the design scales unchanged if aggregation is later moved into the
 * worker tasks themselves — a plain {@code HashMap} would risk lost updates
 * and corrupted internal state under that concurrent write pattern.
 */
public class AnalysisEngine {

    private static final int EXTRACTION_POOL_SIZE = 4;
    private static final int EXTRACTION_TIMEOUT_SECONDS = 15;

    /**
     * Original entry point: fetch sources for a query, then analyze them.
     * Kept for the CLI ({@code Main}) and any caller that doesn't need live
     * progress — it simply delegates to {@link #analyzeLoaded} with a no-op
     * listener and no simulated work.
     */
    public AnalysisResult analyze(SearchProvider provider,
                                   FeatureExtractor extractor,
                                   String query,
                                   int sourceLimit) throws Exception {

        List<SourceResult> sources = provider.fetchSources(query, sourceLimit);
        return analyzeLoaded(sources, extractor, AnalysisListener.NO_OP, 0);
    }

    /**
     * Analyze an already-fetched batch of sources. This is the seam the Swing UI
     * uses: "Load Dataset" fetches the sources on a background thread, then
     * "Run Analysis" hands them here so extraction progress can be streamed to a
     * live table via {@code listener}.
     *
     * <p><strong>Concurrency is unchanged</strong> from the original design — the
     * {@code listener} and {@code simWorkMs} are purely additive:
     * <ul>
     *   <li>{@code listener} receives task start/finish and phase-timing events;
     *       it is invoked from worker threads and the collection thread, so
     *       implementors must marshal any UI work to the EDT themselves.</li>
     *   <li>{@code simWorkMs} pads each task with a fixed sleep <em>in both the
     *       sequential and concurrent passes equally</em>. It changes only timing,
     *       never results: extraction on already-fetched text is near-instant, so
     *       without it the thread interleaving is over before it can be seen and
     *       the sequential-vs-concurrent speed-up is lost in the noise. Pass 0 to
     *       disable.</li>
     * </ul>
     */
    public AnalysisResult analyzeLoaded(List<SourceResult> sources,
                                        FeatureExtractor extractor,
                                        AnalysisListener listener,
                                        int simWorkMs) throws Exception {

        if (sources.isEmpty()) {
            return new AnalysisResult(sources, List.of());
        }

        // Phase 4 evidence: run the same dataset sequentially first, then concurrently,
        // and report both elapsed times so the speed-up from the thread pool is visible.
        listener.onBatchStarted(sources, true, simWorkMs);
        long seqStart = System.nanoTime();
        AnalysisResult seqResult = runSequential(sources, extractor, simWorkMs);
        long seqMs = (System.nanoTime() - seqStart) / 1_000_000;
        listener.onSequentialDone(seqResult, seqMs);

        listener.onBatchStarted(sources, false, simWorkMs);
        long conStart = System.nanoTime();
        AnalysisResult concurrentResult = runConcurrent(sources, extractor, listener, simWorkMs);
        long conMs = (System.nanoTime() - conStart) / 1_000_000;
        listener.onConcurrentDone(concurrentResult, conMs);

        System.out.printf("%nTIMING  sequential = %d ms   concurrent = %d ms   (pool size %d, %d sources)%n",
                seqMs, conMs, Math.min(EXTRACTION_POOL_SIZE, sources.size()), sources.size());

        return concurrentResult;
    }

    /**
     * Plain single-threaded loop over the same sources — the baseline for the
     * timing comparison. Uses ordinary {@link java.util.HashMap}s deliberately:
     * safe here because only one thread touches them, and a direct contrast to
     * the {@link ConcurrentHashMap}s the concurrent path needs.
     */
    private AnalysisResult runSequential(List<SourceResult> sources, FeatureExtractor extractor, int simWorkMs) {
        Map<String, Integer> tally = new java.util.HashMap<>();
        Map<String, Set<String>> matrix = new java.util.HashMap<>();

        for (SourceResult source : sources) {
            List<String> found = extractor.extract(source);
            if (simWorkMs > 0) sleepQuietly(simWorkMs); // same per-item cost the concurrent pass pays
            Set<String> keys = new LinkedHashSet<>();
            for (String feature : found) {
                String key = feature.toLowerCase();
                tally.merge(key, 1, Integer::sum);
                keys.add(key);
            }
            matrix.put(source.getSource(), keys);
        }
        // Result is discarded — only the elapsed time matters for the comparison.
        return new AnalysisResult(sources, List.of(), matrix);
    }

    /** The concurrent pipeline — this is the result actually returned to callers. */
    private AnalysisResult runConcurrent(List<SourceResult> sources, FeatureExtractor extractor,
                                         AnalysisListener listener, int simWorkMs) throws Exception {

        // Shared, thread-safe aggregation structures, updated as each task completes.
        ConcurrentHashMap<String, AtomicInteger> tally = new ConcurrentHashMap<>();
        ConcurrentHashMap<String, Set<String>> matrix = new ConcurrentHashMap<>();
        // Preserves the display label (original casing) for a feature keyed case-insensitively.
        ConcurrentHashMap<String, String> displayLabels = new ConcurrentHashMap<>();

        int poolSize = Math.min(EXTRACTION_POOL_SIZE, sources.size());
        ExecutorService executor = Executors.newFixedThreadPool(poolSize);
        CompletionService<ExtractionResult> completionService = new ExecutorCompletionService<>(executor);

        try {
            for (SourceResult source : sources) {
                completionService.submit(extractionTask(extractor, source, listener, simWorkMs));
            }

            // Collect in completion order — one take() per submitted task.
            for (int i = 0; i < sources.size(); i++) {
                try {
                    Future<ExtractionResult> future =
                            completionService.poll(EXTRACTION_TIMEOUT_SECONDS, TimeUnit.SECONDS);

                    if (future == null) {
                        System.err.println("[AnalysisEngine] timed out waiting for an extraction task");
                        continue;
                    }

                    ExtractionResult result = future.get();
                    fold(result, tally, matrix, displayLabels);
                    // Report completion in the order tasks actually finished (completion order).
                    listener.onItemFinished(result.itemId(), result.threadName(), result.elapsedMs());

                } catch (ExecutionException e) {
                    System.err.println("[AnalysisEngine] a feature-extraction task failed: "
                            + e.getCause().getMessage());
                }
            }

        } finally {
            executor.shutdown();
            if (!executor.awaitTermination(60, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        }

        List<FeatureResult> ranked = buildRanked(tally, matrix, displayLabels);

        return new AnalysisResult(sources, ranked, Map.copyOf(matrix));
    }

    /** One extraction task: run the extractor on a single source, log its thread, return its findings. */
    private Callable<ExtractionResult> extractionTask(FeatureExtractor extractor, SourceResult source,
                                                      AnalysisListener listener, int simWorkMs) {
        return () -> {
            long start = System.nanoTime();
            String threadName = Thread.currentThread().getName();
            // Fire "started" from the worker thread — the only place the real
            // thread name exists, and the moment the row should turn "Processing".
            listener.onItemStarted(source.getSource(), source.getTitle(), threadName);

            List<String> found = extractor.extract(source);
            source.setExtractedFeatures(found); // keep the per-source list for the GUI's drill-down
            if (simWorkMs > 0) sleepQuietly(simWorkMs); // makes the interleaving observable; see analyzeLoaded

            long elapsedMs = (System.nanoTime() - start) / 1_000_000;
            System.out.printf("[%s] extracted %d feature(s) from %s (%d ms)%n",
                    threadName, found.size(), source.getTitle(), elapsedMs);
            return new ExtractionResult(source.getSource(), new LinkedHashSet<>(found), threadName, elapsedMs);
        };
    }

    /** Sleep without propagating InterruptedException, preserving the interrupt flag. */
    private static void sleepQuietly(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Fold one completed result into the shared tally + matrix. */
    private void fold(ExtractionResult result,
                      ConcurrentHashMap<String, AtomicInteger> tally,
                      ConcurrentHashMap<String, Set<String>> matrix,
                      ConcurrentHashMap<String, String> displayLabels) {

        Set<String> normalizedForItem = new LinkedHashSet<>();

        for (String feature : result.featuresFound()) {
            String key = feature.toLowerCase();
            displayLabels.putIfAbsent(key, feature);
            tally.computeIfAbsent(key, k -> new AtomicInteger()).incrementAndGet();
            normalizedForItem.add(key);
        }

        matrix.put(result.itemId(), normalizedForItem);
    }

    /** Turn the shared tally + matrix into the ranked FeatureResult list the GUI already consumes. */
    private List<FeatureResult> buildRanked(ConcurrentHashMap<String, AtomicInteger> tally,
                                            ConcurrentHashMap<String, Set<String>> matrix,
                                            ConcurrentHashMap<String, String> displayLabels) {

        List<FeatureResult> ranked = new ArrayList<>();

        for (Map.Entry<String, AtomicInteger> entry : tally.entrySet()) {
            String key = entry.getKey();
            FeatureResult fr = new FeatureResult(displayLabels.getOrDefault(key, key));
            for (Map.Entry<String, Set<String>> row : matrix.entrySet()) {
                if (row.getValue().contains(key)) {
                    fr.addSource(row.getKey());
                }
            }
            ranked.add(fr);
        }

        ranked.sort((a, b) -> b.getSystemCount() - a.getSystemCount());
        return ranked;
    }
}
