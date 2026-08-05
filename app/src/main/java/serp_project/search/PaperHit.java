package serp_project.search;

/**
 * Metadata for one paper returned by {@link SemanticScholarClient}. Fields
 * are nullable except {@code title} — not every paper has an open-access
 * PDF or an abstract on record.
 */
public class PaperHit {

    private final String title;
    private final String abstractText;
    private final String pdfUrl;
    private final String url;

    public PaperHit(String title, String abstractText, String pdfUrl, String url) {
        this.title = title;
        this.abstractText = abstractText;
        this.pdfUrl = pdfUrl;
        this.url = url;
    }

    public String getTitle() {
        return title;
    }

    public String getAbstractText() {
        return abstractText;
    }

    public String getPdfUrl() {
        return pdfUrl;
    }

    public String getUrl() {
        return url;
    }
}
