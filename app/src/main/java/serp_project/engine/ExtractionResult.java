package serp_project.engine;

import java.util.Set;

/**
 * What a single extraction task hands back to the pipeline: which source it
 * ran on, the set of features/sub-headings found in that one source, plus the
 * name of the worker thread that produced it and how long that took.
 *
 * Kept as its own small record (rather than mutating the {@code SourceResult}
 * in place) so that {@link AnalysisEngine} can collect these via an
 * {@code ExecutorCompletionService} in completion order and fold each one
 * into the shared thread-safe tally/matrix as it arrives. The {@code threadName}
 * and {@code elapsedMs} are captured inside the worker task and carried here so
 * the completion-collection loop can report them to an {@link AnalysisListener}
 * without touching thread-local state.
 */
public record ExtractionResult(String itemId, Set<String> featuresFound,
                               String threadName, long elapsedMs) {

    /** Convenience for callers/tests that don't care about timing metadata. */
    public ExtractionResult(String itemId, Set<String> featuresFound) {
        this(itemId, featuresFound, "", 0L);
    }
}
