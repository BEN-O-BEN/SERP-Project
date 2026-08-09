package serp_project.analysis;

import serp_project.model.SourceResult;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Spec-aligned sub-heading extractor for Assignment 1 Part 2 (deep-learning
 * journal papers). It reuses the same structural line detection as
 * {@link HeadingFeatureExtractor}, but then <em>normalizes</em> each detected
 * heading against a fixed canonical vocabulary
 * ({@code Abstract, Introduction, Related Work, Methodology, Results,
 * Discussion, Conclusion, References}).
 *
 * <p>Per Section 2 of the spec, a heading that matches none of the canonical
 * terms is <strong>not</strong> silently dropped — it is bucketed as
 * {@code "Other / Uncategorized"} so it still contributes to the "what's
 * actually distinctive across the papers" count. Each canonical heading is
 * emitted at most once per source (the extractor returns a set), which is what
 * makes the downstream per-heading system count meaningful.
 */
public class NormalizedHeadingExtractor implements FeatureExtractor {

    private static final Pattern NUMBERED = Pattern.compile(
            "^\\s*(?:(?:\\d{1,2}(?:\\.\\d{1,2})*)|(?:[IVXLC]{1,6}))[.)]?\\s+([A-Za-z][A-Za-z0-9,&\\-/ ]{2,60})\\s*$");
    private static final Pattern PLAIN_HEADING = Pattern.compile("^[A-Za-z][A-Za-z0-9,&\\-/ ]{2,45}$");

    // canonical term -> the synonyms/substrings that map onto it (all lower-case)
    private static final Map<String, List<String>> VOCABULARY = Map.of(
            "Abstract", List.of("abstract", "summary"),
            "Introduction", List.of("introduction", "background", "overview"),
            "Related Work", List.of("related work", "literature review", "prior work", "related literature"),
            "Methodology", List.of("methodology", "method", "methods", "approach", "materials and methods",
                    "proposed model", "proposed method", "model architecture", "experimental setup"),
            "Results", List.of("results", "experiments", "experimental results", "evaluation", "findings"),
            "Discussion", List.of("discussion", "analysis"),
            "Conclusion", List.of("conclusion", "conclusions", "concluding remarks", "future work"),
            "References", List.of("references", "bibliography", "works cited"));

    private static final String OTHER = "Other / Uncategorized";
    private static final int MAX_WORDS = 7;

    @Override
    public List<String> extract(SourceResult source) {

        String content = source.getContent();
        if (content == null || content.isBlank()) {
            return List.of();
        }

        Set<String> canonical = new LinkedHashSet<>();

        for (String rawLine : content.split("\\r?\\n")) {

            String line = rawLine.strip();
            if (line.isEmpty() || line.split("\\s+").length > MAX_WORDS) {
                continue;
            }

            String heading = detectHeading(line);
            if (heading == null) {
                continue;
            }

            canonical.add(normalize(heading));
        }

        return new ArrayList<>(canonical);
    }

    private String detectHeading(String line) {
        Matcher numbered = NUMBERED.matcher(line);
        if (numbered.matches()) {
            return numbered.group(1).strip();
        }
        if (!line.contains(".") && PLAIN_HEADING.matcher(line).matches()) {
            return line;
        }
        return null;
    }

    /** Map a raw heading onto its canonical term, or the "other" bucket. */
    private String normalize(String heading) {
        String lower = heading.toLowerCase();
        for (Map.Entry<String, List<String>> entry : VOCABULARY.entrySet()) {
            for (String synonym : entry.getValue()) {
                if (lower.equals(synonym) || lower.startsWith(synonym + " ") || lower.contains(synonym)) {
                    return entry.getKey();
                }
            }
        }
        return OTHER;
    }
}
