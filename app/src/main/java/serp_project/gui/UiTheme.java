package serp_project.gui;

import java.awt.Color;
import java.awt.Font;

/**
 * Central place for the app's fonts and status colors, so the live table,
 * matrix, and status bar stay visually consistent. Package-private — this is
 * an internal styling helper, not part of any public API.
 */
final class UiTheme {

    private UiTheme() {}

    // Fonts
    static final Font BASE_FONT   = new Font("SansSerif", Font.PLAIN, 13);
    static final Font BOLD_FONT   = new Font("SansSerif", Font.BOLD, 13);
    static final Font MONO_FONT   = new Font("Monospaced", Font.PLAIN, 12);
    static final Font STATUS_FONT = new Font("SansSerif", Font.BOLD, 15);
    static final Font SECTION_FONT = new Font("SansSerif", Font.BOLD, 13);

    // Status colors for the live concurrency table
    static final Color PROCESSING_BG = new Color(255, 244, 214); // amber  — task in flight
    static final Color DONE_BG       = new Color(222, 245, 224); // green  — task finished
    static final Color ROW_BASE      = Color.WHITE;              // queued, even rows
    static final Color ROW_ALT       = new Color(247, 247, 247); // queued, odd rows
    static final Color ABSENT_BG     = new Color(253, 253, 253); // matrix: feature absent

    static final Color TEXT          = new Color(40, 40, 40);
    static final Color ACCENT        = new Color(66, 133, 244);  // matches the bar chart
    static final Color GRID          = new Color(226, 226, 226);
}
