# SERP Analyzer — COS 202 Assignment 1

A multithreaded Java/Swing program that fetches Search Engine Results Pages
(SERP) for any query, analyzes them concurrently, and visualizes the results.

## What changed in this refactor

The original zip had a half-finished refactor: a working flat package
(`serp_project.*`) sitting next to empty stub files under `analysis/`,
`fetch/`, `model/`. That mix was the main source of compile errors. This
version is a single, consistent package structure with everything actually
implemented:

| Problem in the original code | Fix |
|---|---|
| `Main.java` assigned `List<String>` (URLs) to `List<SourceResult>` — didn't compile | `SearchProvider.fetchSources()` now returns ready-to-use `SourceResult`s directly |
| `ResearchPaperProvider.search()` always returned an empty list | Real implementation via the free Semantic Scholar API + PDFBox full-text extraction |
| Duplicate classes: real ones in the root package, empty stubs in `model/`/`fetch/`/`analysis/` | Migrated everything into one clean package layout, duplicates removed |
| Dead JavaFX files (`MainController.java`, `MainView.fxml`) that the app never used (entry point is Swing's `MainApp`) | Removed |
| No feature/heading extraction, no "categorise by number of systems", no visualization — the actual assignment requirements | Implemented: `KeywordFeatureExtractor`, `HeadingFeatureExtractor`, `FeatureAggregator`, `FeatureChartPanel` |
| SerpApi key hardcoded in source | Read from the `SERP_API_KEY` environment variable instead |

## Project structure

```
app/src/main/java/serp_project/
├── Main.java                    Optional CLI smoke test (not the GUI entry point)
├── model/
│   ├── SourceResult.java        A fetched page/paper/file + its computed score/features
│   └── FeatureResult.java       A feature/heading + how many sources ("systems") had it
├── fetch/                       Callable<SourceResult> tasks — one per source, run in a pool
│   ├── WebFetcherTask.java      Jsoup — strips a web page down to text
│   ├── PaperFetcherTask.java    PDFBox — extracts full text from an open-access PDF
│   └── FileReaderTask.java      Reads a local .txt file (offline demo mode)
├── search/                      SearchProvider implementations ("where sources come from")
│   ├── SearchProvider.java      Interface: query -> List<SourceResult>
│   ├── SerpApiClient.java       HTTP client for SerpApi (needs SERP_API_KEY)
│   ├── SemanticScholarClient.java  HTTP client for Semantic Scholar (free, no key)
│   ├── WebSearchProvider.java   Web Pages source
│   ├── ResearchPaperProvider.java  Research Papers source
│   └── LocalFileSearchProvider.java  Local Files source (offline demo)
├── analysis/                    FeatureExtractor implementations ("what to compute")
│   ├── FeatureExtractor.java    Interface: SourceResult -> List<String>
│   ├── KeywordFeatureExtractor.java  Distinctive features (n-gram phrase mining)
│   ├── HeadingFeatureExtractor.java  Sub-headings (structural line heuristics)
│   ├── FeatureAggregator.java   Ranks features by number of distinct sources
│   └── RelevanceScorer.java     Keyword relevance score, for "normal search" ranking
├── engine/
│   ├── AnalysisEngine.java      The multithreaded pipeline: fetch -> extract (parallel) -> rank
│   └── AnalysisResult.java      Holder for (sources, ranked features)
└── gui/
    ├── MainApp.java             Entry point
    ├── MainFrame.java           Query box, Source/Analysis selectors, results + chart panes
    ├── SearchController.java    Wires the GUI to AnalysisEngine via SwingWorker
    └── FeatureChartPanel.java   Dependency-free bar chart (the "visualization" requirement)
```

## How the two multithreading stages work

1. **Fetch stage** (inside each `SearchProvider`): once you have a list of
   URLs/papers/files, an `ExecutorService` fetches all of them concurrently
   instead of one at a time.
2. **Analysis stage** (`AnalysisEngine`): a second `ExecutorService` runs
   the chosen `FeatureExtractor` on every fetched source concurrently, then
   `FeatureAggregator` combines the per-source results and ranks them by
   how many distinct sources ("systems") contain each feature.

Both pools tolerate individual failures/timeouts — one slow or broken
source is skipped and logged rather than aborting the whole run.

## Why it's dynamic, not hardcoded

Two independent selectors in the GUI, both work with any query you type:

- **Source**: Web Pages / Research Papers / Local Files — this is the
  "normal search vs research paper" toggle.
- **Analysis**: Relevance Ranking / Distinctive Features / Sub-Headings —
  what to compute from whatever sources come back.

`KeywordFeatureExtractor` and `HeadingFeatureExtractor` react to whatever
text they're given (frequency mining / structural line patterns) — there's
no hardcoded "crime" or "deep learning" keyword list anywhere. To reproduce
the two things the lecturer asked for specifically:

- **Requirement 1** — Source: *Research Papers*, Analysis: *Distinctive
  Features*, Query: `crime reporting`
- **Requirement 2** — Source: *Research Papers*, Analysis: *Sub-Headings*,
  Query: `deep learning models`

The "Sources" spinner defaults to 10 (the assignment's minimum) and goes up
to 30.

## Configuration

### SerpApi key (needed for the "Web Pages" source)

The key is read from an environment variable, not hardcoded:

```bash
# macOS/Linux
export SERP_API_KEY="your-key-here"

# Windows (PowerShell)
$env:SERP_API_KEY = "your-key-here"

# Windows (cmd)
set SERP_API_KEY=your-key-here
```

In VS Code, you can also add it to a `.vscode/launch.json` run configuration
under `"env": { "SERP_API_KEY": "..." }` so it's set automatically when you
press Run.

**"Research Papers" needs no key** — Semantic Scholar's search API is free
and keyless. If you don't want to deal with SerpApi at all while developing,
use the Research Papers or Local Files source.

### Local Files (offline demo mode)

Points at the bundled `sources/` folder by default and reads every `.txt`
file in it concurrently. Useful for demoing the fetch → analyze → visualize
pipeline without any internet access at all — handy if the demo machine's
network is unreliable.

## Running it

### From a terminal

```bash
./gradlew run
```

### From VS Code

Your setup — Gradle 9.4.0 + a separately-installed Java 21 alongside a
default Java 26 — should work as-is, because `app/build.gradle` declares:

```groovy
java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}
```

`settings.gradle` already includes the `foojay-resolver-convention` plugin,
so Gradle will locate (or, with internet access, auto-download) a Java 21
toolchain regardless of what your default `JAVA_HOME` points at — you do
**not** need to make Java 21 your system default.

To make sure VS Code's Java extension sees both JDKs instead of only the
default one, add this to your workspace `.vscode/settings.json` (adjust
paths to wherever you installed each JDK):

```json
{
  "java.configuration.runtimes": [
    { "name": "JavaSE-21", "path": "/path/to/jdk-21", "default": true },
    { "name": "JavaSE-26", "path": "/path/to/jdk-26" }
  ]
}
```

Then reload the window and run `Gradle: Refresh Gradle Project` from the
command palette. If VS Code still shows red squiggles after that, run
`./gradlew --stop` once to kill any stale Gradle daemon left over from a
previous JDK, then reopen the project.

### Running the tests

```bash
./gradlew test
```

`RelevanceScorerTest`, `KeywordFeatureExtractorTest`,
`HeadingFeatureExtractorTest`, and `FeatureAggregatorTest` are pure logic
tests with no network dependency, so they'll run (and should pass) even
with no internet access at all.

## Known limitations (worth mentioning if asked in a viva)

- `KeywordFeatureExtractor` uses frequency-driven n-gram mining, not real
  NLP (no POS tagging / noun-phrase chunking). It's a defensible heuristic
  for a course assignment, but a production system would use something
  like OpenNLP or spaCy for cleaner candidate phrases.
- `HeadingFeatureExtractor` relies on line breaks surviving into the
  extracted text, which is true for PDFBox output but not for Jsoup's
  `.body().text()` on a web page (HTML collapses whitespace). Sub-heading
  detection is consequently far more reliable on the Research Papers
  source than on Web Pages — this is expected, and the GUI's empty-result
  message says so.
- SerpApi's free tier has a monthly search quota; Semantic Scholar's public
  API has a shared rate limit if you search very rapidly.
