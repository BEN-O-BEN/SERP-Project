/*
 * Generates "SERP Analyzer — Project Documentation.docx".
 * Run:  node gen-report.js
 */
const fs = require("fs");
const {
  Document, Packer, Paragraph, TextRun, HeadingLevel, AlignmentType,
  TableOfContents, PageBreak, Table, TableRow, TableCell, WidthType,
  BorderStyle, ShadingType, LevelFormat, PositionalTab, PositionalTabAlignment,
  PositionalTabLeader,
} = require("docx");

// ---- palette (mirrors the app's FlatLaf theme) ----------------------------
const ACCENT = "2563EB";
const ACCENT_DARK = "1E3A8A";
const INK = "1F2937";
const MUTED = "6B7280";
const RULE = "D1D5DB";
const CODE_BG = "F3F4F6";
const HEAD_BG = "E8EEFB";
const ZEBRA = "F7F9FC";
const BODY = "Calibri";
const MONO = "Consolas";

// ---- small helpers --------------------------------------------------------
const kids = [];
const push = (...xs) => xs.forEach((x) => kids.push(x));

function para(text, opts = {}) {
  return new Paragraph({
    spacing: { after: opts.after ?? 120, line: 276, ...(opts.before ? { before: opts.before } : {}) },
    alignment: opts.align,
    children: [new TextRun({ text, font: BODY, size: opts.size ?? 21, color: opts.color ?? INK, italics: opts.italics, bold: opts.bold })],
  });
}

// paragraph built from an array of {text, bold, italics, code, color} runs
function rich(runs, opts = {}) {
  return new Paragraph({
    spacing: { after: opts.after ?? 120, line: 276 },
    children: runs.map((r) => new TextRun({
      text: r.text, bold: r.bold, italics: r.italics,
      font: r.code ? MONO : BODY, size: r.code ? 19 : (opts.size ?? 21),
      color: r.color ?? (r.code ? ACCENT_DARK : INK),
    })),
  });
}

function h1(text) {
  return new Paragraph({ heading: HeadingLevel.HEADING_1, spacing: { before: 320, after: 140 },
    children: [new TextRun({ text, font: BODY, bold: true, size: 30, color: ACCENT_DARK })] });
}
function h2(text) {
  return new Paragraph({ heading: HeadingLevel.HEADING_2, spacing: { before: 220, after: 100 },
    children: [new TextRun({ text, font: BODY, bold: true, size: 25, color: INK })] });
}
function h3(text) {
  return new Paragraph({ heading: HeadingLevel.HEADING_3, spacing: { before: 160, after: 80 },
    children: [new TextRun({ text, font: BODY, bold: true, size: 22, color: ACCENT })] });
}

function bullet(text, level = 0) {
  return new Paragraph({ numbering: { reference: "bul", level }, spacing: { after: 60, line: 268 },
    children: [new TextRun({ text, font: BODY, size: 21, color: INK })] });
}
function bulletRich(runs, level = 0) {
  return new Paragraph({ numbering: { reference: "bul", level }, spacing: { after: 60, line: 268 },
    children: runs.map((r) => new TextRun({ text: r.text, bold: r.bold, italics: r.italics,
      font: r.code ? MONO : BODY, size: r.code ? 19 : 21, color: r.color ?? (r.code ? ACCENT_DARK : INK) })) });
}
function numbered(text, ref = "num", level = 0) {
  return new Paragraph({ numbering: { reference: ref, level }, spacing: { after: 60, line: 268 },
    children: [new TextRun({ text, font: BODY, size: 21, color: INK })] });
}

// monospace "figure" block: shaded lines with a left accent-ish border
function monoBlock(lines) {
  return lines.map((ln, i) => new Paragraph({
    spacing: { after: i === lines.length - 1 ? 40 : 0, line: 240 },
    shading: { type: ShadingType.CLEAR, fill: CODE_BG, color: "auto" },
    border: {
      left: { style: BorderStyle.SINGLE, size: 18, color: ACCENT, space: 8 },
      ...(i === 0 ? { top: { style: BorderStyle.SINGLE, size: 4, color: RULE, space: 4 } } : {}),
      ...(i === lines.length - 1 ? { bottom: { style: BorderStyle.SINGLE, size: 4, color: RULE, space: 4 } } : {}),
    },
    children: [new TextRun({ text: ln === "" ? " " : ln, font: MONO, size: 18, color: INK })],
  }));
}

function caption(text) {
  return new Paragraph({ spacing: { after: 160, before: 40 }, alignment: AlignmentType.LEFT,
    children: [new TextRun({ text, font: BODY, size: 18, italics: true, color: MUTED })] });
}
// simple 2-col-or-more table with a shaded header row and DXA widths
function table(headers, rows, colW) {
  const total = colW.reduce((a, b) => a + b, 0);
  const cell = (text, w, isHead, alt) => new TableCell({
    width: { size: w, type: WidthType.DXA },
    shading: { type: ShadingType.CLEAR, fill: isHead ? HEAD_BG : (alt ? ZEBRA : "FFFFFF"), color: "auto" },
    margins: { top: 40, bottom: 40, left: 90, right: 90 },
    children: [new Paragraph({ spacing: { after: 0, line: 252 },
      children: (Array.isArray(text) ? text : [{ text }]).map((r) => new TextRun({
        text: r.text, bold: isHead || r.bold, italics: r.italics,
        font: r.code ? MONO : BODY, size: r.code ? 18 : 19,
        color: isHead ? ACCENT_DARK : (r.color ?? INK) })) })],
  });
  const headRow = new TableRow({ tableHeader: true,
    children: headers.map((hh, i) => cell(hh, colW[i], true, false)) });
  const bodyRows = rows.map((r, ri) => new TableRow({
    children: r.map((c, i) => cell(c, colW[i], false, ri % 2 === 1)) }));
  return new Table({
    columnWidths: colW, width: { size: total, type: WidthType.DXA },
    borders: {
      top: { style: BorderStyle.SINGLE, size: 4, color: RULE },
      bottom: { style: BorderStyle.SINGLE, size: 4, color: RULE },
      left: { style: BorderStyle.SINGLE, size: 4, color: RULE },
      right: { style: BorderStyle.SINGLE, size: 4, color: RULE },
      insideHorizontal: { style: BorderStyle.SINGLE, size: 4, color: RULE },
      insideVertical: { style: BorderStyle.SINGLE, size: 4, color: RULE },
    },
    rows: [headRow, ...bodyRows],
  });
}
function spacer(h = 120) { return new Paragraph({ spacing: { after: h }, children: [] }); }
function rule() {
  return new Paragraph({ spacing: { after: 160, before: 40 },
    border: { bottom: { style: BorderStyle.SINGLE, size: 6, color: RULE, space: 2 } }, children: [] });
}

// ===========================================================================
// TITLE PAGE
// ===========================================================================
push(new Paragraph({ spacing: { before: 1600, after: 0 }, alignment: AlignmentType.CENTER,
  children: [new TextRun({ text: "SERP ANALYZER", font: BODY, bold: true, size: 60, color: ACCENT_DARK })] }));
push(new Paragraph({ spacing: { after: 80 }, alignment: AlignmentType.CENTER,
  children: [new TextRun({ text: "Concurrent Feature & Sub‑Heading Analysis of Research Papers", font: BODY, size: 26, color: INK })] }));
push(new Paragraph({ spacing: { after: 320 }, alignment: AlignmentType.CENTER,
  children: [new TextRun({ text: "Project Documentation", font: BODY, size: 24, italics: true, color: MUTED })] }));
push(new Paragraph({ spacing: { after: 40 }, alignment: AlignmentType.CENTER, border: { top: { style: BorderStyle.SINGLE, size: 6, color: ACCENT, space: 6 } }, children: [] }));
push(new Paragraph({ spacing: { before: 200, after: 60 }, alignment: AlignmentType.CENTER,
  children: [new TextRun({ text: "A multithreaded Java / Swing application", font: BODY, size: 22, color: INK })] }));
push(new Paragraph({ spacing: { after: 60 }, alignment: AlignmentType.CENTER,
  children: [new TextRun({ text: "COS 202 — Assignment 1", font: BODY, size: 22, bold: true, color: ACCENT_DARK })] }));
push(new Paragraph({ spacing: { after: 900 }, alignment: AlignmentType.CENTER,
  children: [new TextRun({ text: "Java 21   •   Gradle   •   FlatLaf Swing UI", font: BODY, size: 20, color: MUTED })] }));
push(new Paragraph({ spacing: { after: 40 }, alignment: AlignmentType.CENTER,
  children: [new TextRun({ text: "Version 1.0.0", font: BODY, size: 20, color: INK })] }));
push(new Paragraph({ spacing: { after: 0 }, alignment: AlignmentType.CENTER,
  children: [new TextRun({ text: "Document generated 11 August 2026", font: BODY, size: 18, color: MUTED })] }));
push(new Paragraph({ children: [new PageBreak()] }));

// ===========================================================================
// TABLE OF CONTENTS
// ===========================================================================
push(new Paragraph({ spacing: { after: 160 }, children: [new TextRun({ text: "Contents", font: BODY, bold: true, size: 30, color: ACCENT_DARK })] }));
push(new TableOfContents("Contents", { hyperlink: true, headingStyleRange: "1-3" }));
push(new Paragraph({ children: [new PageBreak()] }));
// ===========================================================================
// 1. PROJECT OVERVIEW
// ===========================================================================
push(h1("1. Project Overview"));
push(para("SERP Analyzer is a multithreaded Java desktop application that fetches source documents, analyses them concurrently on a fixed pool of worker threads, and visualises the results in a Swing user interface. It was built for a single assignment brief that reuses one analysis pipeline for two distinct tasks; only the dataset and the feature‑extraction rule change between them."));
push(para("The application is deliberately organised so that the concurrency engine is independent of what is being extracted. The same pipeline — fetch, extract in parallel, aggregate, rank, render — drives both parts of the assignment. This separation is the reason a single, well‑tested engine can serve two different analytical goals without duplication."));
push(h2("1.1 What the program does"));
push(bulletRich([{ text: "Fetches sources" }, { text: " — research‑paper full text (via OpenAlex + PDFBox) or web pages (via Serper.dev + jsoup), on background threads so the UI never blocks." }]));
push(bulletRich([{ text: "Extracts features concurrently" }, { text: " — each source is handed to a worker thread that runs a pluggable extractor and returns the set of features (or sub‑headings) it found." }]));
push(bulletRich([{ text: "Aggregates thread‑safely" }, { text: " — results are folded into concurrent maps as each task finishes, tallying how many sources (“systems”) contain each feature." }]));
push(bulletRich([{ text: "Ranks and visualises" }, { text: " — features are ordered by the number of systems that contain them and shown as a ranked table, a presence matrix, and a bar chart." }]));
push(bulletRich([{ text: "Proves the speed‑up" }, { text: " — every run also executes a single‑threaded baseline first, then reports sequential‑vs‑concurrent timing so the benefit of the thread pool is measurable." }]));
push(h2("1.2 Technology stack"));
push(table(
  ["Concern", "Choice", "Notes"],
  [
    [[{ text: "Language / runtime" }], [{ text: "Java 21" }], [{ text: "Toolchain pinned in build.gradle; Gradle locates the JDK" }]],
    [[{ text: "Build tool" }], [{ text: "Gradle (application plugin)" }], [{ text: "Shadow fat‑jar + jpackage installer tasks" }]],
    [[{ text: "UI" }], [{ text: "Swing + FlatLaf 3.7.2" }], [{ text: "Light theme, blue accent; custom card / chart painting" }]],
    [[{ text: "HTML parsing" }], [{ text: "jsoup 1.21.1" }], [{ text: "Strips web pages to text (Web Pages source)" }]],
    [[{ text: "PDF text" }], [{ text: "PDFBox 2.0.30" }], [{ text: "Full‑text extraction from open‑access PDFs" }]],
    [[{ text: "JSON" }], [{ text: "Gson 2.13.1" }], [{ text: "Parses OpenAlex / Serper / Semantic Scholar responses" }]],
    [[{ text: "Testing" }], [{ text: "JUnit Jupiter" }], [{ text: "Network‑free logic tests, incl. a concurrency test" }]],
  ],
  [2600, 2900, 3860],
));
push(caption("Table 1. Libraries and their role. Only FlatLaf touches the UI; the concurrency engine has no third‑party dependencies."));

// ===========================================================================
// 2. ASSIGNMENT REQUIREMENTS
// ===========================================================================
push(h1("2. Assignment Requirements"));
push(para("The brief defines two parts. Both are answered by the same engine, differing only in the dataset queried and the extractor selected."));
push(h2("2.1 Part 1 — Distinctive features of crime‑reporting papers"));
push(para("Identify at least ten distinctive features across a set of crime‑reporting papers and categorise them in order of the number of systems (papers) that have each feature. The output is a ranked list plus the evidence matrix behind it."));
push(rich([{ text: "Extractor: " }, { text: "CrimePaperFeatureExtractor", code: true }, { text: " — twelve binary, structural checks applied to each paper's text (a feature is either present or absent in a given paper)." }]));
push(h2("2.2 Part 2 — Sub‑headings of deep‑learning journal papers"));
push(para("Extract the distinct sub‑headings used across a set of deep‑learning journal papers. Because papers phrase the same section differently, headings are normalised to a canonical vocabulary, and anything unrecognised falls into a single “Other / Uncategorized” bucket so the counts stay meaningful."));
push(rich([{ text: "Extractor: " }, { text: "NormalizedHeadingExtractor", code: true }, { text: " — detects heading lines, maps them onto eight canonical section names, and buckets the remainder." }]));
push(h2("2.3 The common thread: concurrency"));
push(para("The graded emphasis of the assignment is the concurrent processing of sources, not the linguistic sophistication of the extractors. The engine is therefore where the design effort is concentrated, and it is documented in full in Section 4."));
push(new Paragraph({ children: [new PageBreak()] }));
// ===========================================================================
// 3. ARCHITECTURE
// ===========================================================================
push(h1("3. System Architecture"));
push(para("The codebase is layered so that each concern can change independently. A source provider knows how to fetch documents but nothing about analysis; an extractor knows how to score one document but nothing about threading; the engine knows how to run extractors in parallel but nothing about the UI; and the UI observes the engine through a listener interface and never blocks the event thread."));
push(h2("3.1 Package layout"));
push(table(
  ["Package", "Responsibility", "Key types"],
  [
    [[{ text: "model", code: true }], [{ text: "Plain data holders shared by every layer" }], [{ text: "SourceResult, FeatureResult", code: true }]],
    [[{ text: "search", code: true }], [{ text: "Fetch sources for a query (“where from”)" }], [{ text: "SearchProvider, SerperClient, OpenAlexClient", code: true }]],
    [[{ text: "fetch", code: true }], [{ text: "Turn a URL / paper into plain text" }], [{ text: "WebFetcherTask, PaperFetcherTask", code: true }]],
    [[{ text: "analysis", code: true }], [{ text: "Score one source (“what to compute”)" }], [{ text: "FeatureExtractor + implementations", code: true }]],
    [[{ text: "engine", code: true }], [{ text: "The multithreaded pipeline (graded core)" }], [{ text: "AnalysisEngine, AnalysisListener", code: true }]],
    [[{ text: "report", code: true }], [{ text: "Console matrix + CSV rendering" }], [{ text: "PresenceMatrixRenderer", code: true }]],
    [[{ text: "gui", code: true }], [{ text: "Swing shell, live table, charts (EDT‑safe)" }], [{ text: "MainApp, MainFrame, AnalysisPanel", code: true }]],
  ],
  [1900, 4060, 3400],
));
push(caption("Table 2. The seven packages and what each owns."));

push(h2("3.2 Data flow"));
push(para("A single run moves left to right through the layers below. Only the extraction stage is parallel; fetching uses the provider's own I/O threads, and rendering happens on the Swing event thread."));
push(...monoBlock([
  "  User (Swing UI)",
  "      │  query + source type + extractor choice",
  "      ▼",
  "  SearchProvider ──────────► List<SourceResult>      (I/O threads)",
  "   OpenAlex / Serper.dev        title + full text",
  "      │",
  "      ▼",
  "  AnalysisEngine.analyzeLoaded(...)",
  "      │",
  "      ├─ runSequential()   plain HashMap   ── baseline timing",
  "      │",
  "      └─ runConcurrent()   fixed pool of 4 threads",
  "             │  one Callable<ExtractionResult> per source",
  "             ▼",
  "         ExecutorCompletionService  ── collect in COMPLETION order",
  "             │  fold each result as it arrives",
  "             ▼",
  "         ConcurrentHashMap tally + matrix ──► ranked List<FeatureResult>",
  "      │",
  "      ▼",
  "  AnalysisListener  ──►  Swing UI (invokeLater)",
  "        live table • ranked table • presence matrix • bar chart",
]));
push(caption("Figure 1. End‑to‑end data flow. The dashed boundary between the engine and the UI is the AnalysisListener; every callback that touches Swing is marshalled onto the Event Dispatch Thread."));

push(h2("3.3 The threading contract"));
push(para("One rule governs the whole application and keeps it correct under concurrency:"));
push(rich([{ text: "Worker threads never touch Swing. ", bold: true }, { text: "Extraction runs off the event thread; every UI update it triggers is wrapped in " }, { text: "SwingUtilities.invokeLater", code: true }, { text: ". Conversely, all UI construction and mutation happens on the Event Dispatch Thread. The " }, { text: "AnalysisListener", code: true }, { text: " interface is the single, documented crossing point between the two worlds." }]));
push(new Paragraph({ children: [new PageBreak()] }));
// ===========================================================================
// 4. CONCURRENCY DESIGN  (graded core)
// ===========================================================================
push(h1("4. Concurrency Design"));
push(para("This section documents the graded core of the project. Every design choice is stated together with the reason it was made and the alternative it was chosen over, because the point of the assignment is to demonstrate deliberate, defensible concurrent design."));
push(rich([{ text: "All of the behaviour below lives in " }, { text: "engine/AnalysisEngine.java", code: true }, { text: "." }]));

push(h2("4.1 A fixed‑size thread pool"));
push(rich([{ text: "Extraction runs on a fixed pool: " }, { text: "Executors.newFixedThreadPool(poolSize)", code: true }, { text: ", where " }, { text: "poolSize = Math.min(EXTRACTION_POOL_SIZE, sources.size())", code: true }, { text: " and " }, { text: "EXTRACTION_POOL_SIZE = 4", code: true }, { text: "." }]));
push(para("Two rejected alternatives explain the choice:"));
push(bulletRich([{ text: "One thread per source", bold: true }, { text: " — unbounded. A 30‑source run would spawn 30 threads, and a larger dataset could exhaust resources. Rejected." }]));
push(bulletRich([{ text: "A single thread", bold: true }, { text: " — that is just the sequential baseline; it defeats the purpose. Rejected." }]));
push(rich([{ text: "A small fixed pool bounds resource use while still overlapping the CPU‑bound extraction work. Four is a defensible default for extraction on a typical quad‑core machine. Capping at " }, { text: "sources.size()", code: true }, { text: " avoids creating idle threads when there are fewer sources than pool slots." }]));

push(h2("4.2 Completion‑order collection"));
push(rich([{ text: "Each source is submitted as a " }, { text: "Callable<ExtractionResult>", code: true }, { text: " to an " }, { text: "ExecutorCompletionService", code: true }, { text: ". Results are then drained one at a time and folded in " }, { text: "completion order", bold: true }, { text: ", not submission order:" }]));
push(...monoBlock([
  "for (SourceResult source : sources)",
  "    completionService.submit(extractionTask(extractor, source, listener, simWorkMs));",
  "",
  "for (int i = 0; i < sources.size(); i++) {",
  "    Future<ExtractionResult> future =",
  "        completionService.poll(EXTRACTION_TIMEOUT_SECONDS, TimeUnit.SECONDS);",
  "    if (future == null) { /* timed out — log and skip */ continue; }",
  "    ExtractionResult result = future.get();",
  "    fold(result, tally, matrix, displayLabels);",
  "    listener.onItemFinished(result.itemId(), result.threadName(), result.elapsedMs());",
  "}",
]));
push(caption("Figure 2. Submit‑then‑drain loop. Because a completion service hands back whichever task finished first, a fast source is aggregated the moment it is ready instead of waiting behind a slow one earlier in the list."));
push(rich([{ text: "The drain uses " }, { text: "poll(15s)", code: true }, { text: " rather than a blocking " }, { text: "take()", code: true }, { text: ", so a task that hangs cannot stall the whole run forever: after the timeout the loop logs the stall, skips that slot, and moves on. The count of iterations equals the number of submitted tasks, so every result is accounted for exactly once." }]));

push(h2("4.3 Thread‑safe aggregation"));
push(para("As each result arrives it is folded into three shared structures, all concurrent:"));
push(bulletRich([{ text: "ConcurrentHashMap<String, AtomicInteger>", code: true }, { text: " tally — how many distinct sources contain each feature (the ranking signal)." }]));
push(bulletRich([{ text: "ConcurrentHashMap<String, Set<String>>", code: true }, { text: " matrix — which features each individual source contributed (the presence‑matrix evidence)." }]));
push(bulletRich([{ text: "ConcurrentHashMap<String, String>", code: true }, { text: " displayLabels — the original‑casing label for a feature keyed case‑insensitively." }]));
push(...monoBlock([
  "String key = feature.toLowerCase();",
  "displayLabels.putIfAbsent(key, feature);",
  "tally.computeIfAbsent(key, k -> new AtomicInteger()).incrementAndGet();",
]));
push(caption("Figure 3. Folding one feature. computeIfAbsent + AtomicInteger make the increment atomic without an explicit lock."));
push(rich([{ text: "Why concurrent maps when only one thread drains the queue? Because the design is meant to scale unchanged if aggregation is later moved into the worker tasks themselves. Under that pattern a plain " }, { text: "HashMap", code: true }, { text: " would risk lost updates and — during a resize — a corrupted internal state. The concurrent structures are safe regardless of when writes happen, which makes the engine robust to that future change rather than merely correct today." }]));
push(h2("4.4 Visible concurrency and the timing baseline"));
push(rich([{ text: "To make the parallelism observable — and gradeable — each task records the name of the worker thread that ran it and prints a line such as " }, { text: "[pool-1-thread-2] extracted 3 feature(s) from …", code: true }, { text: ". Across a run these lines interleave, visible evidence that work is happening on several threads at once." }]));
push(rich([{ text: "Every run also executes the same dataset " }, { text: "sequentially first", italics: true }, { text: ", then concurrently, and reports both elapsed times:" }]));
push(...monoBlock([
  "TIMING  sequential = 1240 ms   concurrent = 360 ms   (pool size 4, 10 sources)",
]));
push(caption("Figure 4. Illustrative timing line (values depend on dataset and machine). The sequential pass is the baseline the concurrent pass is measured against."));
push(rich([{ text: "The sequential baseline in " }, { text: "runSequential()", code: true }, { text: " deliberately uses plain " }, { text: "HashMap", code: true }, { text: "s — safe there because a single thread touches them — providing a direct, explainable contrast to the concurrent path's " }, { text: "ConcurrentHashMap", code: true }, { text: "s. Its aggregated result is discarded; only its elapsed time matters." }]));
push(h3("Simulated work"));
push(rich([{ text: "Extraction over already‑fetched text is near‑instant, so without help the interleaving would be over before it could be seen and the speed‑up would vanish into measurement noise. A " }, { text: "simWorkMs", code: true }, { text: " parameter pads each task with a fixed sleep — applied " }, { text: "equally to both passes", bold: true }, { text: " — so it changes only timing, never results. It is set from the UI and defaults to 0 for the headless CLI." }]));

push(h2("4.5 Failure handling and shutdown"));
push(para("A single failing extraction must not abort the batch, and the pool must always be released."));
push(bulletRich([{ text: "Per‑task failure", bold: true }, { text: " — " }, { text: "future.get()", code: true }, { text: " is wrapped so an " }, { text: "ExecutionException", code: true }, { text: " is caught, logged with the cause, and skipped; the remaining results are still collected." }]));
push(bulletRich([{ text: "Timeout", bold: true }, { text: " — a null from " }, { text: "poll()", code: true }, { text: " is logged and the slot skipped, so one hung task cannot deadlock the run." }]));
push(bulletRich([{ text: "Orderly shutdown", bold: true }, { text: " — a " }, { text: "finally", code: true }, { text: " block runs " }, { text: "shutdown()", code: true }, { text: ", waits up to 60 s with " }, { text: "awaitTermination", code: true }, { text: ", and falls back to " }, { text: "shutdownNow()", code: true }, { text: " if workers overrun. The pool is released on every path, exception or not." }]));

push(h2("4.6 The listener bridge to the UI"));
push(rich([{ text: "The engine reports progress through " }, { text: "AnalysisListener", code: true }, { text: ", the one seam between worker threads and the UI. Its callbacks fire from different threads by design:" }]));
push(table(
  ["Callback", "Fired from", "Meaning"],
  [
    [[{ text: "onBatchStarted", code: true }], [{ text: "calling thread" }], [{ text: "A pass (sequential or concurrent) is about to begin" }]],
    [[{ text: "onItemStarted", code: true }], [{ text: "worker thread" }], [{ text: "A source is now being processed (row → Processing)" }]],
    [[{ text: "onItemFinished", code: true }], [{ text: "collection thread" }], [{ text: "A result was folded in (row → Done), in completion order" }]],
    [[{ text: "onSequentialDone", code: true }], [{ text: "calling thread" }], [{ text: "Baseline pass finished; carries its elapsed time" }]],
    [[{ text: "onConcurrentDone", code: true }], [{ text: "calling thread" }], [{ text: "Concurrent pass finished; carries results + time" }]],
  ],
  [2900, 2500, 3960],
));
push(caption("Table 3. Listener callbacks. Because some fire off the event thread, the Swing implementation marshals every UI mutation with invokeLater — the contract from Section 3.3."));
push(rich([{ text: "A " }, { text: "NO_OP", code: true }, { text: " implementation lets non‑UI callers (the CLI, tests) reuse the exact same engine with no progress plumbing." }]));
push(new Paragraph({ children: [new PageBreak()] }));
// ===========================================================================
// 5. MODULE REFERENCE
// ===========================================================================
push(h1("5. Module Reference"));
push(para("This section describes the components a maintainer is most likely to touch, grouped by layer."));

push(h2("5.1 Data model"));
push(bulletRich([{ text: "SourceResult", code: true }, { text: " — a fetched document: a source id, a title, its text content, and the list of features extracted from it. The id is the presence‑matrix row key." }]));
push(bulletRich([{ text: "FeatureResult", code: true }, { text: " — a feature plus the set of sources that support it; " }, { text: "getSystemCount()", code: true }, { text: " returns the distinct supporting‑source count, which is the value the ranking sorts on." }]));

push(h2("5.2 Extractors (the analysis package)"));
push(rich([{ text: "All extractors implement " }, { text: "FeatureExtractor", code: true }, { text: ": " }, { text: "List<String> extract(SourceResult)", code: true }, { text: ". Implementations must be stateless and thread‑safe because they run on the pool. Two match the assignment parts exactly:" }]));
push(h3("CrimePaperFeatureExtractor — Part 1"));
push(para("Applies twelve binary, structural checks to each paper. Each is either present or absent, so a paper contributes at most one to each feature's tally:"));
push(table(
  ["#", "Feature", "#", "Feature"],
  [
    [[{ text: "1" }], [{ text: "Has a DOI" }], [{ text: "7" }], [{ text: "Includes a literature review" }]],
    [[{ text: "2" }], [{ text: "Published in a named journal" }], [{ text: "8" }], [{ text: "Reports sample size / data volume" }]],
    [[{ text: "3" }], [{ text: "Title contains a colon" }], [{ text: "9" }], [{ text: "Has a references section" }]],
    [[{ text: "4" }], [{ text: "States a statistical methodology" }], [{ text: "10" }], [{ text: "Contains figures or tables" }]],
    [[{ text: "5" }], [{ text: "Has a structured abstract" }], [{ text: "11" }], [{ text: "Uses crime‑domain terminology" }]],
    [[{ text: "6" }], [{ text: "Lists keywords" }], [{ text: "12" }], [{ text: "Cites a dataset or corpus" }]],
  ],
  [700, 4030, 700, 3930],
));
push(caption("Table 4. The twelve crime‑paper features. Twelve exceeds the assignment's minimum of ten."));
push(h3("NormalizedHeadingExtractor — Part 2"));
push(rich([{ text: "Detects heading lines (numbered or short title‑case lines, capped at a few words), then normalises each onto one of eight canonical sections — " }, { text: "Abstract, Introduction, Related Work, Methodology, Results, Discussion, Conclusion, References", italics: true }, { text: " — with anything unrecognised collected under " }, { text: "Other / Uncategorized", italics: true }, { text: ". Normalisation is what makes counts comparable across papers that phrase the same section differently." }]));
push(para("Two further general‑purpose extractors exist and are selectable in the UI, but the two above are the ones that answer the brief precisely."));

push(h2("5.3 Sources and fetching"));
push(bulletRich([{ text: "SearchProvider", code: true }, { text: " — the interface every source implements: " }, { text: "query → List<SourceResult>", code: true }, { text: "." }]));
push(bulletRich([{ text: "ResearchPaperProvider", code: true }, { text: " — uses OpenAlex (free, no key) to find papers, then PDFBox to pull full text from open‑access PDFs, falling back to title + abstract when no PDF is reachable. This is the default source and needs no configuration." }]));
push(bulletRich([{ text: "WebSearchProvider", code: true }, { text: " — uses Serper.dev for search results and jsoup to reduce each page to text. Requires an API key (Section 11)." }]));
push(bulletRich([{ text: "OpenAlexClient, SemanticScholarClient, SerperClient", code: true }, { text: " — the thin HTTP/JSON clients behind the providers; " }, { text: "CombinedSearchProvider", code: true }, { text: " merges web and paper results." }]));
push(rich([{ text: "Note: the search client for web results is " }, { text: "SerperClient", code: true }, { text: " (Serper.dev). Earlier notes referred to a SerpApi client; the current, authoritative name in the code is " }, { text: "SerperClient", code: true }, { text: "." }]));
push(new Paragraph({ children: [new PageBreak()] }));
push(h2("5.4 The GUI layer"));
push(bulletRich([{ text: "MainApp", code: true }, { text: " — the entry point; installs the FlatLaf look‑and‑feel and application font, then shows the main frame." }]));
push(bulletRich([{ text: "MainFrame", code: true }, { text: " — a tabbed shell holding one AnalysisPanel per assignment part." }]));
push(bulletRich([{ text: "AnalysisPanel", code: true }, { text: " — the load / run flow, the live concurrency table, and the results tabs. It is the AnalysisListener implementation, and it marshals every engine callback onto the event thread. Results and visualisation dominate the layout; setup controls, the live table, and the event log are tucked into collapsible sections." }]));
push(bulletRich([{ text: "CardPanel, CollapsibleSection", code: true }, { text: " — custom‑painted rounded “card” surfaces; the latter folds its body away behind a clickable header." }]));
push(bulletRich([{ text: "FeatureChartPanel", code: true }, { text: " — a dependency‑free bar chart of the ranked features." }]));
push(bulletRich([{ text: "LiveTaskTableModel, MatrixTableModel", code: true }, { text: " and the cell renderers — the table models and status/checkmark shading behind the live table and presence matrix." }]));
push(bulletRich([{ text: "LiveTableCaptureDemo", code: true }, { text: " — an offline, network‑free harness that boots the real panel, drives a concurrent run with simulated work, and snapshots the live table mid‑interleave to a PNG. Useful for generating evidence screenshots without a live search." }]));

push(h2("5.5 Reporting"));
push(rich([{ text: "PresenceMatrixRenderer", code: true }, { text: " produces the two Section‑3 outputs from an " }, { text: "AnalysisResult", code: true }, { text: ": a plain‑text presence matrix (rows = sources, columns = features, X / · per cell) plus a ranked summary, and a CSV form with binary 1 / 0 cells that opens directly in a spreadsheet for a conditional‑formatting heatmap." }]));

// ===========================================================================
// 6. BUILD, RUN & PACKAGE
// ===========================================================================
push(h1("6. Building, Running & Packaging"));
push(para("The project is a standard Gradle build. The wrapper pins the Gradle version and the Java 21 toolchain, so no manual JDK juggling is required."));
push(h2("6.1 Everyday commands"));
push(table(
  ["Command", "What it does"],
  [
    [[{ text: "./gradlew run", code: true }], [{ text: "Launch the Swing GUI (reads .env for the Web Pages key)" }]],
    [[{ text: "./gradlew test", code: true }], [{ text: "Run all tests — network‑free, so they pass offline" }]],
    [[{ text: "./gradlew shadowJar", code: true }], [{ text: "Build the self‑contained fat jar (serp‑analyzer.jar)" }]],
    [[{ text: "./gradlew runCapture", code: true }], [{ text: "Regenerate the live‑table screenshot (offline harness)" }]],
    [[{ text: "./gradlew jpackage", code: true }], [{ text: "Build the Windows .exe installer (Windows + WiX only)" }]],
  ],
  [3300, 6060],
));
push(caption("Table 5. Common Gradle tasks."));
push(h2("6.2 Running the fat jar"));
push(para("The shadow jar bundles every dependency, so it runs anywhere a Java 21 runtime is present:"));
push(...monoBlock([
  "./gradlew shadowJar",
  "java -jar app/build/libs/serp-analyzer.jar",
]));
push(h2("6.3 The Windows installer"));
push(rich([{ text: "The " }, { text: "jpackage", code: true }, { text: " task produces a self‑contained installer, " }, { text: "SERP Analyzer-1.0.0.exe", code: true }, { text: ", that bundles its own Java runtime — end users need no separate JDK. It is Windows‑only (it uses " }, { text: "--type exe", code: true }, { text: ") and requires the WiX Toolset v3 on the PATH; on other platforms the task skips itself with a message rather than failing." }]));
push(bulletRich([{ text: "The task stages only the fat jar into a clean input directory, so exactly one application jar is bundled." }]));
push(bulletRich([{ text: "The bundled runtime lists the modules the app actually touches (Swing, TLS EC ciphers for HTTPS, logging, and a few JDK internals) explicitly, so a minimised runtime cannot drop something needed at run time." }]));
push(bulletRich([{ text: "Windows integration: Start‑Menu entry, desktop shortcut, an install‑directory chooser, and per‑user install (no admin prompt)." }]));
push(new Paragraph({ children: [new PageBreak()] }));
// ===========================================================================
// 7. USAGE GUIDE
// ===========================================================================
push(h1("7. Usage Guide"));
push(para("The window has one tab per assignment part. Each tab follows the same three‑step rhythm: choose what to analyse, load the dataset, then run the concurrent analysis and read the results."));
push(h2("7.1 Running Part 1 — crime‑paper features"));
push(numbered("Open the Part 1 tab.", "u1"));
push(numbered("Set Source to Research Papers, Analysis to Crime‑Paper Features (spec), and the query to “crime reporting”.", "u1"));
push(numbered("Leave the Sources count at its default of 10 (the assignment minimum; it can go up to 30).", "u1"));
push(numbered("Click Load Dataset — papers are fetched on a background thread; the live table fills with queued rows.", "u1"));
push(numbered("Click Run Analysis — rows flip Queued → Processing → Done as worker threads pick them up, and the ranked table, presence matrix, and bar chart populate.", "u1"));
push(h2("7.2 Running Part 2 — normalised headings"));
push(rich([{ text: "Identical steps on the Part 2 tab, but choose Analysis = " }, { text: "Normalized Headings (spec)", code: false, italics: true }, { text: " and query = “deep learning models”. Sub‑heading detection is far more reliable on research papers than on web pages, because it relies on line breaks that survive PDF extraction but not a web page's flattened text." }]));
push(h2("7.3 Reading the results"));
push(bulletRich([{ text: "Live concurrency table", bold: true }, { text: " — the proof of parallelism: multiple rows sit in the amber Processing state at once, and rows reach Done in completion order, not the order they were queued." }]));
push(bulletRich([{ text: "Ranked table", bold: true }, { text: " — features ordered by the number of systems that contain them; this is the direct answer to “categorise features by number of systems having each feature.”" }]));
push(bulletRich([{ text: "Presence matrix", bold: true }, { text: " — the evidence: one row per source, a checkmark where that source has that feature." }]));
push(bulletRich([{ text: "Bar chart", bold: true }, { text: " — the same ranking, visualised." }]));
push(bulletRich([{ text: "Timing", bold: true }, { text: " — the sequential‑vs‑concurrent comparison is printed to the console (and surfaced in the UI's status area)." }]));
push(h2("7.4 The optional command‑line smoke test"));
push(rich([{ text: "A headless entry point, " }, { text: "serp_project.Main", code: true }, { text: ", runs the same engine with the no‑op listener and prints the matrix, ranked summary, and a " }, { text: "presence-matrix.csv", code: true }, { text: " file. It is a smoke test, not the application entry point:" }]));
push(...monoBlock([
  "./gradlew run -PmainClass=serp_project.Main --args=\"crime reporting\"",
]));

// ===========================================================================
// 8. TESTING
// ===========================================================================
push(h1("8. Testing"));
push(para("Every test is pure logic with no network dependency, so the suite passes even with no internet access. The tests cover the two axes that matter: that each extractor computes the right features, and that the engine is genuinely concurrent and collects correctly."));
push(table(
  ["Test", "Proves"],
  [
    [[{ text: "AnalysisEngineConcurrencyTest", code: true }], [{ text: "Multi‑thread interleaving and completion‑order collection actually happen" }]],
    [[{ text: "CrimePaperFeatureExtractorTest", code: true }], [{ text: "The twelve binary checks fire on the right inputs" }]],
    [[{ text: "NormalizedHeadingExtractorTest", code: true }], [{ text: "Headings normalise to canonical names; the rest bucket as “Other”" }]],
    [[{ text: "KeywordFeatureExtractorTest", code: true }], [{ text: "The general n‑gram extractor mines features as expected" }]],
    [[{ text: "HeadingFeatureExtractorTest", code: true }], [{ text: "Structural heading detection on line‑broken text" }]],
    [[{ text: "FeatureAggregatorTest", code: true }], [{ text: "Ranking by distinct‑source count is correct" }]],
    [[{ text: "PresenceMatrixRendererTest", code: true }], [{ text: "The console matrix and CSV render correctly" }]],
  ],
  [4300, 5060],
));
push(caption("Table 6. Test suite. AnalysisEngineConcurrencyTest is the one that defends the graded core."));
push(rich([{ text: "Run them all with " }, { text: "./gradlew test", code: true }, { text: "." }]));
push(new Paragraph({ children: [new PageBreak()] }));
// ===========================================================================
// 9. DESIGN DECISIONS
// ===========================================================================
push(h1("9. Design Decisions & Trade‑offs"));
push(para("The decisions that shaped the project, each with its rationale:"));
push(bulletRich([{ text: "Pool of four, not per‑source or single. ", bold: true }, { text: "Bounds resource use while overlapping CPU‑bound work; the two extremes are rejected in Section 4.1." }]));
push(bulletRich([{ text: "Completion‑order collection. ", bold: true }, { text: "A fast source is aggregated as soon as it finishes, so throughput is not held hostage by the slowest item's position in the list." }]));
push(bulletRich([{ text: "Concurrent maps even with a single drain thread. ", bold: true }, { text: "Correct today and safe if aggregation later moves into the workers — robustness over the minimum that works." }]));
push(bulletRich([{ text: "A sequential baseline on every run. ", bold: true }, { text: "It costs time but produces the visible speed‑up evidence the assignment is graded on. In a production tool it would sit behind a flag." }]));
push(bulletRich([{ text: "Pluggable extractors behind one interface. ", bold: true }, { text: "The engine is oblivious to what is being extracted, which is why one pipeline serves both parts." }]));
push(bulletRich([{ text: "A listener as the only UI seam. ", bold: true }, { text: "It keeps the engine free of Swing and localises the “marshal to the event thread” rule to one implementation." }]));
push(bulletRich([{ text: "Simulated work, applied to both passes equally. ", bold: true }, { text: "Makes the interleaving observable without ever changing the results." }]));

// ===========================================================================
// 10. KNOWN LIMITATIONS
// ===========================================================================
push(h1("10. Known Limitations"));
push(bulletRich([{ text: "The general extractors use frequency‑driven n‑gram mining and line heuristics, not full NLP. Defensible for a course project; a production system would use a proper NLP toolkit." }]));
push(bulletRich([{ text: "Heading detection depends on line breaks surviving into the text — reliable for PDF output, unreliable for a web page flattened to a single block. Sub‑heading analysis is therefore far more accurate on Research Papers." }]));
push(bulletRich([{ text: "The crime‑paper checks are intentionally simple regex heuristics; they work well on full text but can misfire on very short abstracts." }]));
push(bulletRich([{ text: "Free APIs have rate/quota limits (Serper.dev's free tier; OpenAlex under rapid requests)." }]));
push(bulletRich([{ text: "The sequential baseline runs on every analyze() call for the timing comparison; in a shipping product it would be optional." }]));

// ===========================================================================
// 11. CONFIGURATION & SECURITY
// ===========================================================================
push(h1("11. Configuration & Security"));
push(rich([{ text: "Only the Web Pages source needs configuration; Research Papers works with no key. The application reads a Serper.dev key from the environment variable " }, { text: "SERPER_API_KEY", code: true }, { text: " (with " }, { text: "SERP_API_KEY", code: true }, { text: " accepted for legacy compatibility), or from a project‑root " }, { text: ".env", code: true }, { text: " file that the " }, { text: "run", code: true }, { text: " task loads automatically." }]));
push(...monoBlock([
  "# .env  (project root — copy from .env.sample)",
  "SERPER_API_KEY=your-serper-api-key-here",
]));
push(h2("11.1 Handling the key safely"));
push(bulletRich([{ text: "The .env file is git‑ignored and must never be committed. This document deliberately contains no key value.", }]));
push(bulletRich([{ text: "Treat any key that has been shared or committed as exposed, and rotate it from the provider's dashboard." }]));
push(bulletRich([{ text: ".env.sample", code: true, }, { text: " documents the expected variable name without carrying a real secret." }]));
push(rule());
push(para("This document describes SERP Analyzer v1.0.0. The authoritative source of truth is always the code itself — in particular engine/AnalysisEngine.java for the concurrency design summarised in Section 4.", { italics: true, color: MUTED, size: 19 }));

// ===========================================================================
// ASSEMBLE + WRITE
// ===========================================================================
const doc = new Document({
  creator: "SERP Analyzer",
  title: "SERP Analyzer — Project Documentation",
  description: "Project documentation for the SERP Analyzer assignment",
  numbering: { config: [
    { reference: "bul", levels: [
      { level: 0, format: LevelFormat.BULLET, text: "•", alignment: AlignmentType.LEFT, style: { paragraph: { indent: { left: 460, hanging: 260 } } } },
      { level: 1, format: LevelFormat.BULLET, text: "◦", alignment: AlignmentType.LEFT, style: { paragraph: { indent: { left: 920, hanging: 260 } } } },
    ] },
    { reference: "num", levels: [ { level: 0, format: LevelFormat.DECIMAL, text: "%1.", alignment: AlignmentType.LEFT, style: { paragraph: { indent: { left: 460, hanging: 260 } } } } ] },
    { reference: "u1", levels: [ { level: 0, format: LevelFormat.DECIMAL, text: "%1.", alignment: AlignmentType.LEFT, style: { paragraph: { indent: { left: 460, hanging: 260 } } } } ] },
  ] },
  styles: { default: { document: { run: { font: BODY, size: 21, color: INK } } } },
  sections: [{
    properties: { page: { margin: { top: 1200, bottom: 1200, left: 1300, right: 1300 } } },
    children: kids,
  }],
});

Packer.toBuffer(doc).then((buf) => {
  const out = "SERP Analyzer — Project Documentation.docx";
  fs.writeFileSync(out, buf);
  console.log("wrote", out, buf.length, "bytes");
});









