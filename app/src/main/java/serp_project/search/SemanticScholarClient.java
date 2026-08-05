package serp_project.search;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Thin client for the free, keyless Semantic Scholar Graph API
 * (https://api.semanticscholar.org/graph/v1/paper/search). This is what
 * backs "Research Papers" as a source type — no API key setup needed,
 * which keeps the research-paper path working out of the box even before
 * SERP_API_KEY is configured.
 */
public final class SemanticScholarClient {

    private static final String ENDPOINT = "https://api.semanticscholar.org/graph/v1/paper/search";

    private SemanticScholarClient() {
    }

    public static List<PaperHit> searchPapers(String query, int limit) throws Exception {

        String encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8);

        String urlString = ENDPOINT
                + "?query=" + encodedQuery
                + "&limit=" + limit
                + "&fields=title,abstract,openAccessPdf,url";

        HttpURLConnection connection = (HttpURLConnection) URI.create(urlString).toURL().openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(8000);

        int status = connection.getResponseCode();
        if (status != 200) {
            throw new IllegalStateException("Semantic Scholar request failed with HTTP " + status);
        }

        StringBuilder response = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {

            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
        }

        JsonObject json = JsonParser.parseString(response.toString()).getAsJsonObject();

        List<PaperHit> papers = new ArrayList<>();

        if (json.has("data")) {
            JsonArray data = json.getAsJsonArray("data");

            for (int i = 0; i < data.size() && i < limit; i++) {
                JsonObject paper = data.get(i).getAsJsonObject();

                String title = (paper.has("title") && !paper.get("title").isJsonNull())
                        ? paper.get("title").getAsString() : "Untitled";

                String abstractText = (paper.has("abstract") && !paper.get("abstract").isJsonNull())
                        ? paper.get("abstract").getAsString() : null;

                String url = (paper.has("url") && !paper.get("url").isJsonNull())
                        ? paper.get("url").getAsString() : null;

                String pdfUrl = null;
                if (paper.has("openAccessPdf") && paper.get("openAccessPdf").isJsonObject()) {
                    JsonObject pdfObj = paper.getAsJsonObject("openAccessPdf");
                    if (pdfObj.has("url") && !pdfObj.get("url").isJsonNull()) {
                        pdfUrl = pdfObj.get("url").getAsString();
                    }
                }

                papers.add(new PaperHit(title, abstractText, pdfUrl, url));
            }
        }

        return papers;
    }
}
