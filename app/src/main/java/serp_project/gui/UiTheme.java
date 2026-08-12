package serp_project.gui;

import java.awt.Color;
import java.awt.Font;

/**
 * Central place for the app's fonts and colors, so the banner, toolbar, live
 * table, matrix, chart, and status bar all share one visual language:
 * a light surface with a single blue accent. Package-private — this is an
 * internal styling helper, not part of any public API.
 *
 * <p>Purely cosmetic: nothing here touches the concurrency engine, the
 * extractors, or the data-loading layer.
 */
final class UiTheme {

    private UiTheme() {}

    // --- Fonts (a clear hierarchy: header ▸ section ▸ label/body ▸ mono) -----
    static final Font HEADER_FONT  = new Font("SansSerif", Font.BOLD, 18);  // banner title
    static final Font SUBHEAD_FONT = new Font("SansSerif", Font.PLAIN, 13); // banner body
    static final Font SECTION_FONT = new Font("SansSerif", Font.BOLD, 13);  // titled borders, table headers
    static final Font LABEL_FONT   = new Font("SansSerif", Font.PLAIN, 13); // form labels
    static final Font BASE_FONT    = new Font("SansSerif", Font.PLAIN, 13); // table body
    static final Font BOLD_FONT    = new Font("SansSerif", Font.BOLD, 13);
    static final Font MONO_FONT    = new Font("Monospaced", Font.PLAIN, 12); // event log only
    static final Font STATUS_FONT  = new Font("SansSerif", Font.BOLD, 14);  // stat card figures
    static final Font PILL_FONT    = new Font("SansSerif", Font.BOLD, 11);  // status badges

    // --- Core palette (light + blue accent) ---------------------------------
    static final Color ACCENT       = new Color(37, 99, 235);   // #2563EB primary blue
    static final Color ACCENT_DARK  = new Color(29, 78, 216);   // #1D4ED8 header text / hovers
    static final Color ACCENT_SOFT  = new Color(219, 234, 254); // #DBEAFE tint for header row
    static final Color TEXT         = new Color(30, 41, 59);    // #1E293B slate-800
    static final Color MUTED        = new Color(100, 116, 139); // #64748B slate-500
    static final Color SURFACE      = new Color(255, 255, 255); // cards
    static final Color CANVAS       = new Color(244, 246, 250); // window background
    static final Color CARD_BORDER  = new Color(226, 232, 240); // #E2E8F0
    static final Color GRID         = new Color(229, 233, 240);

    // --- Table row shading (soft, consistent across all three tables) -------
    static final Color ROW_BASE     = Color.WHITE;
    static final Color ROW_ALT      = new Color(246, 249, 253); // barely-there blue-gray
    static final Color ABSENT_BG    = new Color(250, 251, 253); // matrix: feature absent

    // --- Live-table row fills by status -------------------------------------
    static final Color PROCESSING_BG = new Color(255, 248, 225); // soft amber — task in flight
    static final Color DONE_BG       = new Color(233, 247, 237); // soft green — task finished

    // --- Status pill badges (solid fills + white text so the badge shape reads
    //     even when the whole row is tinted the same hue) --------------------
    static final Color PILL_DONE_BG       = new Color(22, 163, 74);   // green-600
    static final Color PILL_DONE_FG       = Color.WHITE;
    static final Color PILL_PROCESSING_BG = new Color(217, 119, 6);   // amber-600
    static final Color PILL_PROCESSING_FG = Color.WHITE;
    static final Color PILL_QUEUED_BG     = new Color(148, 163, 184); // slate-400
    static final Color PILL_QUEUED_FG     = Color.WHITE;
}
