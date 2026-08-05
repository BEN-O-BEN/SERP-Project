package serp_project.analysis;

import serp_project.model.SourceResult;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts section/sub-heading-like lines from a source's text, e.g.
 * "1. Introduction", "2.3 Related Work", "Methodology". Works best on
 * full-text papers, since PDFBox's text extraction keeps original line
 * breaks (a real heading really is its own short line); it degrades
 * gracefully on flatter web text where those line breaks are gone.
 *
 * The detection is structural (numbering pattern, or a short capitalised
 * standalone line), not a fixed dictionary of section names — so it isn't
 * hardcoded to deep-learning papers specifically and would work as well on
 * a paper about any other subject.
 *
 * Content before the first "Abstract" heading is skipped before scanning —
 * a PDF's title page (title, author affiliations, institutional address,
 * publication date) is made of short, capitalised, punctuation-free lines
 * that are structurally indistinguishable from real section headings, so
 * without this the title page itself becomes the single biggest source of
 * false positives. If no "Abstract" line can be found, the full content is
 * scanned unchanged rather than silently discarding everything.
 *
 * A trailing 1-3 digit token is also stripped from any detected heading —
 * a Table of Contents entry like "Related Work ..... 12" loses its dot
 * leader in plain-text extraction, leaving the page number glued directly
 * onto the heading text (e.g. "Related Work 12").
 */
public class HeadingFeatureExtractor implements FeatureExtractor {

    // e.g. "1. Introduction", "2.3 Related Work", "III. Methodology"
    private static final Pattern NUMBERED = Pattern.compile(
            "^\\s*(?:(?:\\d{1,2}(?:\\.\\d{1,2})*)|(?:[IVXLC]{1,6}))[.)]?\\s+([A-Z][A-Za-z0-9,&\\-/ ]{2,60})\\s*$");

    // A short, capitalised, punctuation-free standalone line — generic heading shape
    private static final Pattern PLAIN_HEADING = Pattern.compile("^[A-Z][A-Za-z0-9,&\\-/ ]{2,45}$");

    private static final Pattern ABSTRACT_HEADING = Pattern.compile("(?im)^\\s*abstract\\b");
    private static final Pattern TRAILING_PAGE_NUMBER = Pattern.compile("\\s+\\d{1,3}$");

    private static final int MAX_WORDS = 7;
    private static final int TOP_N_PER_SOURCE = 12;

    @Override
    public List<String> extract(SourceResult source) {

        String content = source.getContent();
        if (content == null || content.isBlank()) {
            return List.of();
        }

        content = skipFrontMatter(content);

        Map<String, Integer> counts = new LinkedHashMap<>();

        for (String rawLine : content.split("\\r?\\n")) {

            String line = rawLine.strip();

            if (line.isEmpty() || line.split("\\s+").length > MAX_WORDS) {
                continue;
            }

            String heading = null;

            Matcher numbered = NUMBERED.matcher(line);
            if (numbered.matches()) {
                heading = numbered.group(1);
            } else if (!line.contains(".") && PLAIN_HEADING.matcher(line).matches()) {
                heading = line;
            }

            if (heading != null) {
                String normalized = normalize(heading);
                if (!normalized.isBlank()) {
                    counts.merge(normalized, 1, Integer::sum);
                }
            }
        }

        return counts.keySet().stream()
                .sorted((a, b) -> counts.get(b) - counts.get(a))
                .limit(TOP_N_PER_SOURCE)
                .toList();
    }

    private String skipFrontMatter(String content) {
        Matcher m = ABSTRACT_HEADING.matcher(content);
        return m.find() ? content.substring(m.start()) : content;
    }

    private String normalize(String heading) {
        String cleaned = TRAILING_PAGE_NUMBER.matcher(heading.strip()).replaceAll("");
        if (cleaned.length() < 3) {
            return "";
        }
        return Character.toUpperCase(cleaned.charAt(0)) + cleaned.substring(1);
    }
}