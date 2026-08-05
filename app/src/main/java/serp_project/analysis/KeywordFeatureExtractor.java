package serp_project.analysis;

import serp_project.model.SourceResult;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts distinctive multi-word phrases ("features") from a source's
 * text using frequency-driven n-gram mining: repeated 2-3 word phrases that
 * don't start or end on a stopword are treated as feature candidates.
 *
 * Nothing here is hardcoded to a specific domain — the same code surfaces
 * phrases like "SOS Button" or "Real Time Tracking" for crime-reporting
 * sources and "Convolutional Neural Network" or "Transfer Learning" for
 * deep-learning sources, because it reacts to whatever text it's given
 * rather than a fixed keyword list. That's what makes it usable for any
 * query, not just the two the lecturer named.
 *
 * Candidates are ranked by in-document frequency but NOT required to repeat
 * within a single document — short articles tend to paraphrase or abbreviate
 * a concept after its first mention (e.g. "Artificial Intelligence" then
 * "AI") rather than repeat the exact phrase, so a same-document repeat
 * requirement was found (via real testing against short sample articles) to
 * silently return zero features far too often. Real cross-document
 * filtering — which is what "number of systems having the feature" is
 * actually measuring — happens afterwards in {@link FeatureAggregator}, so
 * one-off phrases from a single document that nobody else mentions simply
 * end up ranked at the bottom rather than needing to be excluded here.
 *
 * Content is truncated at a References/Bibliography heading (if any) before
 * mining begins — full-text PDFs from {@code PaperFetcherTask} include the
 * paper's citation list, and widely-cited works (author names, "Retrieved
 * [date]" web-citation boilerplate) recur across enough papers to survive
 * {@link FeatureAggregator}'s cross-source count on their own merit, so
 * that filter alone can't tell a famous citation apart from a real
 * recurring concept. Cutting the bibliography out here means it's never
 * turned into candidate phrases in the first place. Sub-heading extraction
 * is unaffected — {@link HeadingFeatureExtractor} still sees the full text,
 * since "References" is itself a legitimate section heading worth keeping.
 */
public class KeywordFeatureExtractor implements FeatureExtractor {

    private static final Pattern WORD = Pattern.compile("[A-Za-z][A-Za-z\\-]{1,}");
    private static final Pattern REFERENCES_HEADING = Pattern.compile(
            "(?im)^\\s*(?:\\d{1,2}[.)]?\\s*)?(references|bibliography|works cited)\\s*$");
    private static final int MIN_PHRASE_LEN = 2;
    private static final int MAX_PHRASE_LEN = 3;
    private static final int TOP_N_PER_SOURCE = 15;

    @Override
    public List<String> extract(SourceResult source) {

        String content = source.getContent();
        if (content == null || content.isBlank()) {
            return List.of();
        }

        content = truncateAtReferences(content);

        List<String> tokens = tokenize(content);
        Map<String, Integer> phraseCounts = new LinkedHashMap<>();

        for (int len = MIN_PHRASE_LEN; len <= MAX_PHRASE_LEN; len++) {
            for (int i = 0; i + len <= tokens.size(); i++) {

                List<String> window = tokens.subList(i, i + len);

                if (StopWords.isStopWord(window.get(0)) || StopWords.isStopWord(window.get(window.size() - 1))) {
                    continue;
                }

                String phrase = titleCase(String.join(" ", window));
                phraseCounts.merge(phrase, 1, Integer::sum);
            }
        }

        return phraseCounts.entrySet().stream()
                .sorted((a, b) -> b.getValue() - a.getValue())
                .limit(TOP_N_PER_SOURCE)
                .map(Map.Entry::getKey)
                .toList();
    }

    private String truncateAtReferences(String content) {
        Matcher m = REFERENCES_HEADING.matcher(content);
        return m.find() ? content.substring(0, m.start()) : content;
    }

    private List<String> tokenize(String content) {
        List<String> tokens = new ArrayList<>();
        Matcher matcher = WORD.matcher(content);
        while (matcher.find()) {
            tokens.add(matcher.group());
        }
        return tokens;
    }

    private String titleCase(String phrase) {
        StringBuilder sb = new StringBuilder();
        for (String part : phrase.split(" ")) {
            if (part.isEmpty()) {
                continue;
            }
            sb.append(Character.toUpperCase(part.charAt(0)))
              .append(part.substring(1).toLowerCase())
              .append(" ");
        }
        return sb.toString().trim();
    }
}