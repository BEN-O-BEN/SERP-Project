package serp_project.search;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Thin HTTP client around <a href="https://serper.dev">Serper.dev</a>'s Google
 * Search endpoint. Returns the organic result URLs for a query — this list of
 * URLs IS the "SERP" the assignment brief describes.
 *
 * <p>Serper differs from SerpApi in protocol: it's a {@code POST} with a JSON
 * body, the key travels in an {@code X-API-KEY} header (not the URL), and the
 * organic results live under the {@code "organic"} key (not
 * {@code "organic_results"}).
 *
 * <p>The API key is read from the {@code SERPER_API_KEY} or {@code SERP_API_KEY}
 * environment variable (or the {@code serper.api.key} system property) rather
 * than being embedded in source — a key committed into a .java file is exposed
 * the moment the repo is pushed anywhere.
 */
public final class SerperClient {

    private static final String ENDPOINT = "https://google.serper.dev/search";

    private SerperClient() {
    }

    public static List<String> searchUrls(String query, int limit) throws Exception {

        String apiKey = resolveApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "No Serper API key found. Set SERPER_API_KEY (or SERP_API_KEY) in your environment "
                            + "or .env file. See README.md \"Configuration\".");
        }

        JsonObject body = new JsonObject();
        body.addProperty("q", query);
        body.addProperty("num", Math.max(limit, 10));

        HttpURLConnection connection = (HttpURLConnection) URI.create(ENDPOINT).toURL().openConnection();
        connection.setRequestMethod("POST");
        connection.setRequestProperty("X-API-KEY", apiKey);
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(8000);
        connection.setDoOutput(true);

        try (OutputStream out = connection.getOutputStream()) {
            out.write(body.toString().getBytes(StandardCharsets.UTF_8));
        }

        int status = connection.getResponseCode();
        if (status != 200) {
            throw new IllegalStateException("Serper request failed with HTTP " + status
                    + (status == 401 || status == 403 ? " (check your SERPER_API_KEY)" : ""));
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

        if (json.has("organic")) {
            JsonArray results = json.getAsJsonArray("organic");

            for (int i = 0; i < results.size() && urls.size() < limit; i++) {
                JsonObject result = results.get(i).getAsJsonObject();
                if (result.has("link")) {
                    urls.add(result.get("link").getAsString());
                }
            }
        }

        return urls;
    }

    private static String resolveApiKey() {
        String key = System.getenv("SERPER_API_KEY");

        if (key == null || key.isBlank()) {
            key = System.getenv("SERP_API_KEY");
        }
        if (key == null || key.isBlank()) {
            key = System.getProperty("serper.api.key");
        }
        return key;
    }
}
