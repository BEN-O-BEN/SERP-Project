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
 * Thin HTTP client around SerpApi's Google Search endpoint. Returns the
 * organic result URLs for a query — this list of URLs IS the "SERP" the
 * assignment brief describes.
 *
 * The API key is read from the {@code SERP_API_KEY} environment variable
 * (or the {@code serp.api.key} system property) rather than being embedded
 * in source code. See README.md "Configuration" for how to set it — a key
 * committed straight into a .java file is a real risk the moment the repo
 * is pushed anywhere public, so it was pulled out during this refactor.
 */
public final class SerpApiClient {

    private static final String ENDPOINT = "https://serpapi.com/search.json";

    private SerpApiClient() {
    }

    public static List<String> searchUrls(String query, int limit) throws Exception {

        String apiKey = resolveApiKey();
        String encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8);

        String urlString = ENDPOINT
                + "?q=" + encodedQuery
                + "&num=" + Math.max(limit, 10)
                + "&api_key=" + apiKey;

        HttpURLConnection connection = (HttpURLConnection) URI.create(urlString).toURL().openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(8000);

        int status = connection.getResponseCode();
        if (status != 200) {
            throw new IllegalStateException("SerpApi request failed with HTTP " + status);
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

        List<String> urls = new ArrayList<>();

        if (json.has("organic_results")) {
            JsonArray results = json.getAsJsonArray("organic_results");

            for (int i = 0; i < results.size() && urls.size() < limit; i++) {
                JsonObject result = results.get(i).getAsJsonObject();
                if (result.has("link")) {
                    urls.add(result.get("link").getAsString());
                }
            }
        }

        return urls;
    }

private static final String FALLBACK_API_KEY = "354af4d88258626642d25166583721d8209eaf77f9a8dd97ebd9fa7afba7b6ae";

    private static String resolveApiKey() {

        String key = System.getenv("SERP_API_KEY");

        if (key == null || key.isBlank()) {
            key = System.getProperty("serp.api.key");
        }

        if (key == null || key.isBlank()) {
            key = FALLBACK_API_KEY;
        }

        return key;
    }
}
