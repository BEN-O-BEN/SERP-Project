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
import java.util.Map;
import java.util.TreeMap;

/**
 * Thin client for the OpenAlex Works API (https://api.openalex.org/works).
 * Unlike Semantic Scholar, OpenAlex has required a free API key for every
 * request since February 2026 — see {@link #resolveApiKey()}. In exchange
 * it covers virtually every academic field, not just CS/physics/math the
 * way arXiv does, and its daily free-usage allowance comfortably covers a
 * student project's worth of searches without the 429s Semantic Scholar's
 * shared, keyless pool produces.
 *
 * OpenAlex doesn't return plaintext abstracts (legal reasons) — it returns
 * an "inverted index" mapping each word to the list of positions it occurs
 * at, which {@link #reconstructAbstract} rebuilds into a normal sentence.
 */
public final class OpenAlexClient {

    private static final String ENDPOINT = "https://api.openalex.org/works";

    private OpenAlexClient() {
    }

    public static List<PaperHit> searchPapers(String query, int limit) throws Exception {

        String apiKey = resolveApiKey();
        String encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8);

        String urlString = ENDPOINT
                + "?search=" + encodedQuery
                + "&per_page=" + limit
                + "&api_key=" + apiKey;

        HttpURLConnection connection = (HttpURLConnection) URI.create(urlString).toURL().openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(8000);

        int status = connection.getResponseCode();
        if (status != 200) {
            throw new IllegalStateException("OpenAlex request failed with HTTP " + status);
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

        if (json.has("results")) {
            JsonArray results = json.getAsJsonArray("results");

            for (int i = 0; i < results.size() && i < limit; i++) {
                JsonObject work = results.get(i).getAsJsonObject();

                String title = (work.has("title") && !work.get("title").isJsonNull())
                        ? work.get("title").getAsString() : "Untitled";

                String abstractText = reconstructAbstract(work);

                String url = (work.has("id") && !work.get("id").isJsonNull())
                        ? work.get("id").getAsString() : null;

                String pdfUrl = extractPdfUrl(work);

                papers.add(new PaperHit(title, abstractText, pdfUrl, url));
            }
        }

        return papers;
    }

    private static String reconstructAbstract(JsonObject work) {
        if (!work.has("abstract_inverted_index") || work.get("abstract_inverted_index").isJsonNull()) {
            return null;
        }

        JsonObject index = work.getAsJsonObject("abstract_inverted_index");
        Map<Integer, String> positioned = new TreeMap<>();

        for (String word : index.keySet()) {
            JsonArray positions = index.getAsJsonArray(word);
            for (int p = 0; p < positions.size(); p++) {
                positioned.put(positions.get(p).getAsInt(), word);
            }
        }

        return String.join(" ", positioned.values());
    }

    private static String extractPdfUrl(JsonObject work) {
        if (!work.has("best_oa_location") || work.get("best_oa_location").isJsonNull()) {
            return null;
        }

        JsonObject location = work.getAsJsonObject("best_oa_location");
        if (location.has("pdf_url") && !location.get("pdf_url").isJsonNull()) {
            return location.get("pdf_url").getAsString();
        }

        return null;
    }

    private static final String FALLBACK_API_KEY = "2dZKLy1DidNhH2PrycGVnA";

    private static String resolveApiKey() {

        String key = System.getenv("OPENALEX_API_KEY");

        if (key == null || key.isBlank()) {
            key = System.getProperty("openalex.api.key");
        }

        if (key == null || key.isBlank()) {
            key = FALLBACK_API_KEY;
        }

        return key;
    }
}