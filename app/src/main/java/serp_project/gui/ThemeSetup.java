package serp_project.gui;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.UIManager;
import java.awt.Color;

/**
 * One place that installs the application look-and-feel, so the production
 * entry point ({@link MainApp}) and the offline screenshot harness
 * ({@link LiveTableCaptureDemo}) render pixel-for-pixel the same theme.
 *
 * <p>Installs FlatLaf's light theme with a blue accent (see
 * {@code resources/serp_project/gui/theme/FlatLaf.properties}) and layers on a
 * few table-header and font tweaks that are awkward to express in the
 * properties file. Purely cosmetic — no effect on threading, extraction, or
 * data loading.
 */
final class ThemeSetup {

    private ThemeSetup() {}

    /** Must be called before any Swing component is created. */
    static void install() {
        // Custom defaults (accent color, arcs, tabs, progress bar) are loaded
        // from FlatLaf.properties in this package and must be registered first.
        FlatLaf.registerCustomDefaultsSource("serp_project.gui.theme");
        FlatLightLaf.setup();

        // Window background: a faint blue-gray canvas so white cards lift off it.
        UIManager.put("Panel.background", UiTheme.CANVAS);

        // Styled, bold, colored table header row (applies to all three tables).
        UIManager.put("TableHeader.background", UiTheme.ACCENT_SOFT);
        UIManager.put("TableHeader.foreground", UiTheme.ACCENT_DARK);
        UIManager.put("TableHeader.separatorColor", new Color(197, 216, 250));
        UIManager.put("TableHeader.bottomSeparatorColor", new Color(197, 216, 250));
        UIManager.put("TableHeader.font", UiTheme.SECTION_FONT);
        UIManager.put("TableHeader.height", 30);

        // Soft zebra striping for tables that use the default renderer.
        UIManager.put("Table.alternateRowColor", UiTheme.ROW_ALT);
        UIManager.put("Table.gridColor", UiTheme.GRID);

        // Titled-border captions in our accent, so section labels read as headings.
        UIManager.put("TitledBorder.titleColor", UiTheme.ACCENT_DARK);
        UIManager.put("TitledBorder.font", UiTheme.SECTION_FONT);

        // Base UI font.
        UIManager.put("defaultFont", UiTheme.BASE_FONT);
    }
}
