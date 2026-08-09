package serp_project.engine;

import serp_project.model.SourceResult;

import java.util.List;

/**
 * Callback interface for observing analysis progress in real time.
 * All callbacks are invoked from worker threads or the calling thread;
 * implementors must marshal Swing updates to the Event Dispatch Thread.
 */
public interface AnalysisListener {

    /**
     * Called once at the start of both sequential and concurrent runs.
     *
     * @param sources       All items to be processed
     * @param sequential    true if about to start the sequential baseline pass; false for concurrent
     * @param simWorkMs     Milliseconds of simulated work added per task (0 = no simulation)
     */
    void onBatchStarted(List<SourceResult> sources, boolean sequential, int simWorkMs);

    /**
     * Called when a worker thread begins processing an item (concurrent run only).
     * This fires from the worker thread that will extract features.
     *
     * @param itemId        Unique identifier (source URL or paper ID)
     * @param title         Display title
     * @param threadName    Name of the worker thread (e.g., "pool-1-thread-2")
     */
    void onItemStarted(String itemId, String title, String threadName);

    /**
     * Called when extraction finishes for one item (concurrent run only).
     * Fires from the completion-collection thread.
     *
     * @param itemId        Unique identifier
     * @param threadName    Name of the worker thread that processed it
     * @param elapsedMs     Wall-clock time spent extracting (includes simulated work if any)
     */
    void onItemFinished(String itemId, String threadName, long elapsedMs);

    /**
     * Called when the sequential baseline pass completes.
     *
     * @param result        Aggregated results (ranked features + presence matrix)
     * @param elapsedMs     Total sequential execution time
     */
    void onSequentialDone(AnalysisResult result, long elapsedMs);

    /**
     * Called when the concurrent pass completes.
     *
     * @param result        Aggregated results (ranked features + presence matrix)
     * @param elapsedMs     Total concurrent execution time
     */
    void onConcurrentDone(AnalysisResult result, long elapsedMs);

    /**
     * No-op implementation for when you don't need live updates.
     */
    AnalysisListener NO_OP = new AnalysisListener() {
        @Override public void onBatchStarted(List<SourceResult> sources, boolean sequential, int simWorkMs) {}
        @Override public void onItemStarted(String itemId, String title, String threadName) {}
        @Override public void onItemFinished(String itemId, String threadName, long elapsedMs) {}
        @Override public void onSequentialDone(AnalysisResult result, long elapsedMs) {}
        @Override public void onConcurrentDone(AnalysisResult result, long elapsedMs) {}
    };
}
