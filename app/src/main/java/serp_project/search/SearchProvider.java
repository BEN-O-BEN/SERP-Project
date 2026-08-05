package serp_project.search;

import serp_project.model.SourceResult;

import java.util.List;

/**
 * A strategy for turning a query into a batch of ready-to-analyze
 * {@link SourceResult}s. Implementations are expected to fetch their
 * sources concurrently (each does its own internal thread pool) since that
 * is the first of the two multithreaded stages the assignment asks for —
 * the second stage, feature/heading extraction, is handled uniformly by
 * {@link serp_project.engine.AnalysisEngine} regardless of which provider
 * supplied the sources.
 */
public interface SearchProvider {

    /**
     * @param query the user's search query — never hardcoded, any topic works
     * @param limit maximum number of sources to return (the assignment
     *              requires at least 10 for the SERP-based tasks)
     */
    List<SourceResult> fetchSources(String query, int limit) throws Exception;
}
