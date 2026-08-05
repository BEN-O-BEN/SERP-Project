package serp_project.analysis;

import org.junit.jupiter.api.Test;
import serp_project.model.SourceResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class HeadingFeatureExtractorTest {

    @Test
    void numberedHeadingsAreDetected() {

        String content = String.join("\n",
                "1. Introduction",
                "This paper presents a new model for image classification.",
                "2. Related Work",
                "Prior approaches relied on hand-crafted features.",
                "3. Methodology",
                "We describe our convolutional architecture here.",
                "4. Conclusion",
                "Our results show strong performance."
        );

        SourceResult source = new SourceResult("test-paper", content);

        List<String> headings = new HeadingFeatureExtractor().extract(source);

        assertTrue(headings.stream().anyMatch(h -> h.equalsIgnoreCase("Introduction")));
        assertTrue(headings.stream().anyMatch(h -> h.equalsIgnoreCase("Related Work")));
        assertTrue(headings.stream().anyMatch(h -> h.equalsIgnoreCase("Methodology")));
        assertTrue(headings.stream().anyMatch(h -> h.equalsIgnoreCase("Conclusion")));
    }

    @Test
    void longSentencesAreNotTreatedAsHeadings() {

        String content = "This is a long sentence that goes on for quite a while and should "
                + "never be mistaken for a section heading by the extractor.";

        SourceResult source = new SourceResult("test-paper", content);

        assertTrue(new HeadingFeatureExtractor().extract(source).isEmpty());
    }
}
