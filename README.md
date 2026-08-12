# SERP Analyzer — COS 202 Assignment 1

A multithreaded Java/Swing program that fetches Search Engine Results Pages
(SERP) for any query, analyzes them concurrently, and visualizes the results.

## Overview

The assignment brief asks for one pipeline reused for two parts:
1. **Distinctive features of crime-reporting papers** (at least 10), categorized by number of systems having each feature.
2. **Distinct sub-headings of deep-learning journal papers**, with heading vocabulary normalization and an "other" bucket.

Both parts run through the same concurrency scaffolding; only the extractor and dataset differ.

## Project structure

```
app/src/main/java/serp_project/
├── Main.java                         Optional CLI smoke test (not the GUI entry point)
├── model/
│   ├── SourceResult.java             A fetched page/paper + its content + extracted features
│   └── FeatureResult.java            A feature/heading + how many sources ("systems") had it
├── fetch/
│   ├── WebFetcherTask.java           Jsoup — strips a web page down to text
│   └── PaperFetcherTask.java         PDFBox — extracts full text from an open-access PDF
├── search/                           SearchProvider implementations
│   ├── SearchProvider.java           Interface: query -> List<SourceResult>
│   ├── SerperClient.java             HTTP client for Serper.dev (needs SERPER_API_KEY)
│   ├── SemanticScholarClient.java    HTTP client for Semantic Scholar (free, no key)
│   ├── OpenAlexClient.java           HTTP client for OpenAlex (free, no key)
│   ├── WebSearchProvider.java        Web Pages source (Serper.dev + Jsoup)
│   ├── ResearchPaperProvider.java    Research Papers source (OpenAlex + PDFBox)
│   └── CombinedSearchProvider.java   Merges Web + Research Paper results
├── analysis/                         FeatureExtractor implementations ("what to compute")
│   ├── FeatureExtractor.java         Interface: SourceResult -> List<String>
│   ├── KeywordFeatureExtractor.java  Distinctive features (frequency-driven n-gram mining)
│   ├── HeadingFeatureExtractor.java  Sub-headings (structural line heuristics)
│   ├── CrimePaperFeatureExtractor.java   12 binary features per the assignment spec
│   ├── NormalizedHeadingExtractor.java   Heading vocabulary normalization + "other" bucket
│   ├── FeatureAggregator.java        Ranks features by number of distinct sources (legacy)
│   └── StopWords.java               Stop-word list for n-gram filtering
├── engine/
│   ├── AnalysisEngine.java           The multithreaded pipeline — concurrency is here
│   ├── AnalysisListener.java         Push-callback channel for live progress (task start/finish, timing)
│   ├── AnalysisResult.java           Holder for (sources, ranked features, presence matrix)
│   └── ExtractionResult.java         Per-task return: {itemId, featuresFound, threadName, elapsedMs}
├── report/
│   └── PresenceMatrixRenderer.java   Console matrix table + CSV export
└── gui/
    ├── MainApp.java                  Entry point (installs system L&F + app-wide font)
    ├── MainFrame.java                Tabbed shell: one AnalysisPanel per assignment part
    ├── AnalysisPanel.java           Load/Run flow, live concurrency table, results tabs (EDT-safe)
    ├── LiveTaskTableModel.java       Live table model: rows flip Queued→Processing→Done
    ├── StatusCellRenderer.java       Amber/green status shading for the live table
    ├── MatrixTableModel.java         Presence-matrix table model (items × features)
    ├── PresenceCellRenderer.java     Checkmark + shading renderer for the matrix
    ├── UiTheme.java                  Shared fonts + status colours
    ├── LiveTableCaptureDemo.java     Offline screenshot harness (./gradlew runCapture)
    └── FeatureChartPanel.java        Dependency-free bar chart
```

### Tests

```
app/src/test/java/serp_project/
├── analysis/
│   ├── KeywordFeatureExtractorTest.java
│   ├── HeadingFeatureExtractorTest.java
│   ├── CrimePaperFeatureExtractorTest.java
│   ├── NormalizedHeadingExtractorTest.java
│   └── FeatureAggregatorTest.java
├── engine/
│   └── AnalysisEngineConcurrencyTest.java   Proves multi-thread interleaving + completion-order collection
└── report/
    └── PresenceMatrixRendererTest.java
```

All tests are pure logic with no network dependency — they will pass even with no internet access.

## Concurrency architecture (the graded part)

The extraction pipeline in [AnalysisEngine.java](app/src/main/java/serp_project/engine/AnalysisEngine.java) is designed to hit every concurrency requirement from the specification:

1. **Fixed thread pool** (`EXTRACTION_POOL_SIZE = 4`) — deliberately not one-thread-per-source (unbounded on a 30-source run) and not a single thread (which would be sequential). 4 is a defensible choice for a CPU-bound extraction workload on a typical quad-core machine.

2. **`ExecutorCompletionService`** — each source is submitted as a `Callable<ExtractionResult>`. Results are collected via `completionService.poll()` in **completion order**, not submission order: a fast source is folded into the results the moment it finishes instead of waiting behind a slow one earlier in the list.

3. **Thread-safe shared aggregation** — as each result arrives, it is folded into two concurrent structures:
   - `ConcurrentHashMap<String, AtomicInteger>` tally — the count of distinct sources ("systems") per feature.
   - `ConcurrentHashMap<String, Set<String>>` matrix — which features each individual source contributed (the presence-matrix evidence).
   
   A plain `HashMap` would risk lost updates and corrupted internal state if aggregation were moved into the worker threads themselves — the `ConcurrentHashMap` design is safe regardless of when writes happen.

4. **Visible concurrency** — each extraction task logs its processing thread name (e.g. `[pool-1-thread-2] extracted 3 feature(s) from ...`), so console output visibly interleaves across workers. The engine also runs the same dataset sequentially first, then concurrently, and prints both elapsed times:
   ```
   TIMING  sequential = X ms   concurrent = Y ms   (pool size 4, N sources)
   ```

5. **Graceful shutdown and failure handling** — `shutdown()` → `awaitTermination(60, SECONDS)` → `shutdownNow()` fallback. A single failing task is caught via `ExecutionException`, logged, and skipped — it does not abort the batch.

The sequential comparator in `runSequential()` deliberately uses plain `HashMap` while `runConcurrent()` uses `ConcurrentHashMap` — a direct, explainable contrast for the write-up's "what would break with a plain HashMap" question.

## Output — presence matrix + ranked summary

Section 3 of the spec requires both:

1. A **presence matrix** (rows = sources, columns = features, `X`/`·` per cell) — the evidence.
2. A **ranked summary** (feature, count, sorted descending) — answers "in order of numbers of systems having the feature."

Both are rendered by [PresenceMatrixRenderer.java](app/src/main/java/serp_project/report/PresenceMatrixRenderer.java). Example console output:

```
PRESENCE MATRIX  (rows = sources, columns = features F1..Fn)
============================================================
Source                  | F1   F2   F3   F4   F5   F6   ...
------------------------------------------------------------
Paper A                 | X    X    ·    X    ·    X    ...
Paper B                 | X    ·    X    ·    X    ·    ...
...

Feature legend:
  F1 = Has a DOI
  F2 = Title contains a colon
  ...

RANKED SUMMARY  (feature — number of systems, descending)
============================================================
 1. Has a DOI                                        12
 2. Title contains a colon                            9
 3. States a statistical methodology                  7
...
```

A CSV file (`presence-matrix.csv`) with binary `1`/`0` cells is also produced — openable in Excel/Sheets for a conditional-formatting heatmap.

## Four analysis modes

| Analysis type | Extractor | Matches spec? |
|---|---|---|
| **Distinctive Features** | `KeywordFeatureExtractor` — frequency n-gram mining | General-purpose |
| **Sub-Headings** | `HeadingFeatureExtractor` — structural line detection | General-purpose |
| **Crime-Paper Features (spec)** | `CrimePaperFeatureExtractor` — 12 binary structural checks | Part 1 exactly |
| **Normalized Headings (spec)** | `NormalizedHeadingExtractor` — vocabulary normalization + other bucket | Part 2 exactly |

The spec extractors are the recommended choices for the two assignment requirements:

- **Requirement 1** — Source: *Research Papers*, Analysis: *Crime-Paper Features (spec)*, Query: `crime reporting`
- **Requirement 2** — Source: *Research Papers*, Analysis: *Normalized Headings (spec)*, Query: `deep learning models`

## Data sources

- **Research Papers** uses the free [OpenAlex](https://openalex.org/) API for search (no key needed), then `PDFBox` for full-text extraction when open-access PDFs are available. Falls back to title + abstract when no PDF is reachable.
- **Web Pages** uses [Serper.dev](https://serper.dev/) (requires `SERPER_API_KEY` environment variable).
- The "Sources" spinner defaults to 10 (the assignment's minimum) and goes up to 30.

## Configuration

### Serper API key (needed for the "Web Pages" source only)

The application reads the Serper API key from environment variables or a project-root `.env` file.

- To use an environment variable, set `SERPER_API_KEY` (or `SERP_API_KEY` for legacy compatibility):

```bash
# macOS / Linux
export SERPER_API_KEY="your-key-here"

# Windows PowerShell
$env:SERPER_API_KEY = "your-key-here"

# Windows cmd
set SERPER_API_KEY=your-key-here
```

- Or create a `.env` file at the project root (you can copy `.env.sample`):

```
SERPER_API_KEY=your-serper-api-key-here
```

Do NOT commit your real API key into the repository. The included `.env.sample` shows the expected variable name.

Research Papers works without any API key.

## Running

### Recommended: the Windows installer (no Java required)

The easiest way to run the app is the native Windows installer. It bundles its
own Java runtime, so **you do not need Java installed** to use it.

1. **Download** `SERP Analyzer-1.0.0.exe` from the [Google Drive folder](https://drive.google.com/drive/folders/1AFxlSraJ8zJNc9PN1yD1zaadNgjMvR_b).
2. **Double-click** it and follow the installer (you can choose the install folder).
3. **Launch** from the Start Menu → **SERP Analyzer** (a desktop shortcut is also created).

That's it — the GUI opens with both assignment tabs ready. Research Papers works
with no API key; for the Web Pages source, set `SERPER_API_KEY` (see
[Configuration](#configuration)) before launching.

#### Building the installer yourself

```bash
./gradlew jpackage
```

This produces `app/build/installer/SERP Analyzer-1.0.0.exe`. Requirements:

- **Windows** (the task is skipped on other platforms).
- **[WiX Toolset v3](https://wixtoolset.org/)** on `PATH` — jpackage's `--type exe`
  uses it to assemble the installer. Install via `winget install WiXToolset.WiX`
  or from the WiX site.
- The JDK 21 toolchain (jpackage ships inside the JDK; Gradle locates it automatically).

### Fallback: run the fat JAR (needs Java 21)

If you already have Java 21 and prefer not to install anything, build and run the
self-contained JAR that bundles all dependencies:

```bash
./gradlew shadowJar
java -jar app/build/libs/serp-analyzer.jar
```

To use the Web Pages source, set `SERPER_API_KEY` in your environment (or a `.env`
file) before running — see [Configuration](#configuration).

### Fallback: run from source with Gradle

```bash
./gradlew run          # Launch the GUI
./gradlew test         # Run all tests (network-free, 12 tests)
```

The CLI smoke test prints the matrix + ranked summary + CSV:

```bash
./gradlew run -PmainClass=serp_project.Main --args="crime reporting app"
```

## Build requirements

Gradle 9.4.0 + Java 21 (toolchain declared in `app/build.gradle` — Gradle handles locating the JDK automatically).

## Known limitations

- `KeywordFeatureExtractor` uses frequency-driven n-gram mining, not real NLP (no POS tagging / noun-phrase chunking). Defensible for a course assignment; a production system would use OpenNLP or spaCy.
- `HeadingFeatureExtractor` relies on line breaks surviving into the extracted text, which is true for PDFBox output but not for Jsoup's `.body().text()` on a web page. Sub-heading detection is far more reliable on Research Papers than Web Pages — the GUI's empty-result message warns about this.
- `CrimePaperFeatureExtractor` regex heuristics are deliberately simple (e.g. "methodology" substring matching). They work well on full-text papers but may produce false positives on very short abstracts.
- Serper.dev's free tier has a monthly search quota; OpenAlex has a shared rate limit if searched very rapidly.
- `runSequential()` runs on every `analyze()` call for the timing comparison. In a production GUI this should be gated behind a flag; for the course demo it provides the "visible concurrency" evidence.
