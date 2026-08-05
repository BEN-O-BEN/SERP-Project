package serp_project.analysis;

import java.util.Set;

/**
 * A small, generic English stopword list. This is a linguistic resource,
 * not a topic — using it doesn't make {@link KeywordFeatureExtractor}
 * hardcoded to any particular subject; the same list applies equally
 * whether the query is "crime reporting" or "deep learning" or anything
 * else.
 */
final class StopWords {

    private StopWords() {
    }

    static final Set<String> WORDS = Set.of(
            "a", "an", "the", "and", "or", "but", "if", "then", "so", "because", "as", "of", "in",
            "on", "at", "for", "to", "from", "by", "with", "about", "against", "between", "into",
            "through", "during", "before", "after", "above", "below", "up", "down", "out", "off",
            "over", "under", "again", "further", "once", "is", "are", "was", "were", "be", "been",
            "being", "have", "has", "had", "having", "do", "does", "did", "doing", "will", "would",
            "shall", "should", "can", "could", "may", "might", "must", "this", "that", "these",
            "those", "it", "its", "they", "them", "their", "we", "our", "you", "your", "i", "he",
            "she", "his", "her", "not", "no", "nor", "only", "own", "same", "than", "too", "very",
            "just", "now", "also", "which", "who", "whom", "what", "when", "where", "why", "how",
            "all", "each", "other", "some", "such", "more", "most", "there", "here", "while"
    );

    static boolean isStopWord(String word) {
        return WORDS.contains(word.toLowerCase());
    }
}
