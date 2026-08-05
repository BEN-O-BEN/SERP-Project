package serp_project.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A single fetched piece of content — a web page or a research paper —
 * plus whatever the analysis stage later computes about it (a relevance
 * score, or a list of extracted features/sub-headings).
 *
 * Kept deliberately provider-agnostic: {@link serp_project.search.WebSearchProvider}
 * and {@link serp_project.search.ResearchPaperProvider} both produce this
 * same type, so everything downstream (analysis, GUI) works identically no
 * matter where the content came from.
 */

public class SourceResult {

    private final String source;   // canonical id: URL, file path, or paper URL/title
    private final String title;
    private final String content;

    private List<String> extractedFeatures = new ArrayList<>();

    public SourceResult(String source, String title, String content) {
        this.source = source;
        this.title = (title == null || title.isBlank()) ? source : title;
        this.content = content == null ? "" : content;
    }

    public SourceResult(String source, String content) {
        this(source, source, content);
    }

    public String getSource() {
        return source;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public List<String> getExtractedFeatures() {
        return Collections.unmodifiableList(extractedFeatures);
    }

    public void setExtractedFeatures(List<String> extractedFeatures) {
        this.extractedFeatures = extractedFeatures == null ? new ArrayList<>() : extractedFeatures;
    }
}
