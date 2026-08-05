package serp_project.fetch;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import serp_project.model.SourceResult;
import serp_project.search.PaperHit;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.concurrent.Callable;

/**
 * Resolves one {@link PaperHit} into a {@link SourceResult}. When the paper
 * has an open-access PDF, the full text is extracted with PDFBox — this is
 * what makes sub-heading detection possible, since headings only survive as
 * distinguishable lines in full-text extraction, not in a one-paragraph
 * abstract. Falls back to title + abstract when no PDF is available or the
 * download fails, so the source still contributes to feature analysis.
 */
public class PaperFetcherTask implements Callable<SourceResult> {

    private static final int TIMEOUT_MS = 10_000;
    private static final long MAX_PDF_BYTES = 20_000_000L; // guard against oversized downloads

    private final PaperHit paper;

    public PaperFetcherTask(PaperHit paper) {
        this.paper = paper;
    }

    @Override
    public SourceResult call() {

        String fullText = tryFetchPdfText();
        String content = (fullText != null && !fullText.isBlank()) ? fullText : buildAbstractFallback();

        if (content == null || content.isBlank()) {
            return null;
        }

        String id = (paper.getUrl() != null) ? paper.getUrl() : paper.getTitle();
        return new SourceResult(id, paper.getTitle(), content);
    }

    private String tryFetchPdfText() {

        if (paper.getPdfUrl() == null) {
            return null;
        }

        try {
            HttpURLConnection connection = (HttpURLConnection) URI.create(paper.getPdfUrl()).toURL().openConnection();
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (compatible; SERP-Analyzer/1.0)");

            if (connection.getResponseCode() != 200) {
                return null;
            }

            long declaredLength = connection.getContentLengthLong();
            if (declaredLength > MAX_PDF_BYTES) {
                System.err.println("[PaperFetcherTask] skipping oversized PDF: " + paper.getTitle());
                return null;
            }

            try (InputStream in = connection.getInputStream();
                 PDDocument document = PDDocument.load(in)) {

                return new PDFTextStripper().getText(document);
            }

        } catch (Exception e) {
            System.err.println("[PaperFetcherTask] PDF fetch failed for \"" + paper.getTitle() + "\": " + e.getMessage());
            return null;
        }
    }

    private String buildAbstractFallback() {
        if (paper.getAbstractText() == null) {
            return null;
        }
        return paper.getTitle() + "\n\n" + paper.getAbstractText();
    }
}
