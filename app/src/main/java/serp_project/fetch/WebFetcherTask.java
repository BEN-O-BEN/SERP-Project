package serp_project.fetch;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import serp_project.model.SourceResult;

import java.util.concurrent.Callable;

/**
 * Fetches a single web page and strips it down to plain text. One instance
 * handles one URL; {@link serp_project.search.WebSearchProvider} submits a
 * batch of these to an {@code ExecutorService} so all URLs in a SERP are
 * downloaded concurrently instead of one after another.
 */
public class WebFetcherTask implements Callable<SourceResult> {

    private static final int TIMEOUT_MS = 8000;

    private final String url;

    public WebFetcherTask(String url) {
        this.url = url;
    }

    @Override
    public SourceResult call() {
        try {
            Document doc = Jsoup.connect(url)
                    .timeout(TIMEOUT_MS)
                    .userAgent("Mozilla/5.0 (compatible; SERP-Analyzer/1.0; UNILAG-Assignment)")
                    .get();
                    doc.select("nav, header, footer, script, style").remove();

            String content = doc.body().text();

            if (content.isBlank()) {
                return null;
            }

            return new SourceResult(url, doc.title(), content);

        } catch (Exception e) {
            System.err.println("[WebFetcherTask] failed to fetch " + url + ": " + e.getMessage());
            return null;
        }
    }
}
