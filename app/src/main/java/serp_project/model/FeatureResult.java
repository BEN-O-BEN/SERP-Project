package serp_project.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A distinctive feature or sub-heading found across one or more sources,
 * plus how many distinct sources ("systems") it was found in. This count is
 * exactly the ranking signal Assignment 1 asks for: "categorise the
 * features in order of numbers of systems having the feature".
 */
public class FeatureResult {

    private final String feature;
    private final List<String> supportingSources = new ArrayList<>();

    public FeatureResult(String feature) {
        this.feature = feature;
    }

    public void addSource(String sourceId) {
        if (!supportingSources.contains(sourceId)) {
            supportingSources.add(sourceId);
        }
    }

    public String getFeature() {
        return feature;
    }

    public int getSystemCount() {
        return supportingSources.size();
    }

    public List<String> getSupportingSources() {
        return Collections.unmodifiableList(supportingSources);
    }
}
