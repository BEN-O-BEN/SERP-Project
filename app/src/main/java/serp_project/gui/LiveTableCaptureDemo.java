package serp_project.gui;

import serp_project.model.SourceResult;

import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Offline, network-free capture harness. Boots the <em>real</em> {@link AnalysisPanel}
 * (same live table, models, and renderers the user sees), injects a synthetic
 * crime-paper dataset, starts a concurrent run with generous simulated work,
 * then snapshots the window the moment the live table shows a genuine mix of
 * Processing and Done rows — the visual proof of interleaving.
 *
 * <p>Not a unit test and not on any production path: run directly to regenerate
 * the screenshot. Requires a display (or a headless-capable toolkit); on a truly
 * headless CI box it will no-op with a message rather than fail a build.
 *
 * <pre>./gradlew -q runCapture  (see build.gradle)  — or run this main() from an IDE</pre>
 */
public final class LiveTableCaptureDemo {

    private LiveTableCaptureDemo() {}

    public static void main(String[] args) throws Exception {
        if (java.awt.GraphicsEnvironment.isHeadless()) {
            System.out.println("[capture] headless environment — cannot render a Swing frame; skipping.");
            return;
        }

        installLookAndFeel();

        String midPath = args.length > 0 ? args[0] : "build/screenshots/live-concurrency-midrun.png";
        String finalPath = args.length > 1 ? args[1] : "build/screenshots/live-concurrency-final.png";
        String chartPath = args.length > 2 ? args[2] : "build/screenshots/chart.png";

        AtomicReference<AnalysisPanel> panelRef = new AtomicReference<>();
        AtomicReference<JFrame> frameRef = new AtomicReference<>();

        // Build the frame + panel on the EDT.
        CountDownLatch built = new CountDownLatch(1);
        SwingUtilities.invokeLater(() -> {
            AnalysisPanel panel = new AnalysisPanel();
            JFrame frame = new JFrame("SERP Feature Analysis — live concurrency (captured)");
            frame.setSize(1180, 940);
            frame.setLocationRelativeTo(null);
            frame.setContentPane(panel);
            frame.setVisible(true);

            panel.setHeaderHtml(AnalysisPanel.bannerHtml(
                    "Part 1 — Distinctive features of crime-reporting papers",
                    "Find at least 10 distinctive features across the papers and rank them by the "
                            + "<b>number of systems (papers) having each feature</b>. Results appear as a ranked table, "
                            + "a presence matrix, and a bar chart."));
            panel.injectDatasetForTesting(syntheticCrimePapers());
            panelRef.set(panel);
            frameRef.set(frame);
            built.countDown();
        });
        built.await();

        // Start the run with big per-item work so the mid-run window is wide.
        SwingUtilities.invokeLater(() -> panelRef.get().startRunForTesting(600));

        LiveTaskTableModel model = panelRef.get().liveModelForTesting();

        // (1) Mid-run: wait for a clean mix — a full first wave Done and the next
        //     wave Processing — so green and amber rows are both on screen.
        boolean midCaptured = false;
        for (int attempt = 0; attempt < 800 && !midCaptured; attempt++) {
            Thread.sleep(20);
            int[] c = statusCounts(model);
            if (c[2] >= 4 && c[1] >= 2) { // done>=4 && processing>=2
                File out = new File(midPath);
                captureFrame(frameRef.get(), out);
                System.out.println("[capture] MID-RUN wrote " + out.getAbsolutePath()
                        + "  (queued=" + c[0] + " processing=" + c[1] + " done=" + c[2] + ")");
                dumpModel(model);
                midCaptured = true;
            }
        }
        if (!midCaptured) {
            System.out.println("[capture] never saw a clean mid-run mix — increase sim work.");
        }

        // (2) Final: wait until every row is Done and results have rendered.
        boolean finalCaptured = false;
        for (int attempt = 0; attempt < 800 && !finalCaptured; attempt++) {
            Thread.sleep(20);
            int[] c = statusCounts(model);
            if (model.getRowCount() > 0 && c[2] == model.getRowCount()) {
                Thread.sleep(500); // let done() render the matrix / ranked / status
                File out = new File(finalPath);
                captureFrame(frameRef.get(), out);
                System.out.println("[capture] FINAL wrote " + out.getAbsolutePath());

                // (3) Chart: switch to the Visualization tab and snapshot it.
                CountDownLatch tabbed = new CountDownLatch(1);
                SwingUtilities.invokeLater(() -> {
                    panelRef.get().selectResultTabForTesting(0); // 0 = Visualization (chart)
                    tabbed.countDown();
                });
                tabbed.await();
                Thread.sleep(300); // let the chart paint
                File chartOut = new File(chartPath);
                captureFrame(frameRef.get(), chartOut);
                System.out.println("[capture] CHART wrote " + chartOut.getAbsolutePath());

                finalCaptured = true;
            }
        }

        SwingUtilities.invokeLater(() -> frameRef.get().dispose());
        // Give the EDT a beat to dispose, then exit.
        Thread.sleep(200);
        System.exit(0);
    }

    /** Returns {queued, processing, done} counts over the whole model. */
    private static int[] statusCounts(LiveTaskTableModel model) {
        int queued = 0, processing = 0, done = 0;
        for (int r = 0; r < model.getRowCount(); r++) {
            switch (model.statusAt(r)) {
                case PROCESSING -> processing++;
                case DONE -> done++;
                default -> queued++;
            }
        }
        return new int[] {queued, processing, done};
    }

    private static void captureFrame(JFrame frame, File out) throws Exception {
        AtomicReference<BufferedImage> imgRef = new AtomicReference<>();
        CountDownLatch painted = new CountDownLatch(1);
        SwingUtilities.invokeAndWait(() -> {
            BufferedImage img = new BufferedImage(
                    frame.getContentPane().getWidth(),
                    frame.getContentPane().getHeight(),
                    BufferedImage.TYPE_INT_ARGB);
            frame.getContentPane().paint(img.getGraphics());
            imgRef.set(img);
            painted.countDown();
        });
        painted.await();
        File parent = out.getParentFile();
        if (parent != null) parent.mkdirs();
        ImageIO.write(imgRef.get(), "png", out);
    }

    private static void dumpModel(LiveTaskTableModel model) {
        for (int r = 0; r < model.getRowCount(); r++) {
            System.out.printf("  row %2d  %-11s  %s%n",
                    r, model.statusAt(r), model.getValueAt(r, 2));
        }
    }

    /** Ten synthetic "crime papers" with varied structure so the matrix isn't uniform. */
    private static List<SourceResult> syntheticCrimePapers() {
        String[] titles = {
                "Crime reporting: a mixed-methods study",
                "Police record digitisation trends",
                "Victim survey methodology and bias",
                "Burglary hotspots: a spatial analysis",
                "Homicide clearance rates over time",
                "Assault under-reporting in urban areas",
                "Offence classification frameworks",
                "Predictive policing and its critics",
                "Corpus study of incident narratives",
                "Statistical models of recidivism",
        };
        List<SourceResult> out = new ArrayList<>();
        for (int i = 0; i < titles.length; i++) {
            StringBuilder c = new StringBuilder();
            c.append("Abstract\nThis paper examines crime and police data.\n");
            if (i % 2 == 0) c.append("Keywords: crime, policing\n");
            if (i % 3 == 0) c.append("We used regression analysis on a dataset of n = ")
                             .append(100 + i * 7).append(" records.\n");
            if (i % 2 == 1) c.append("Related work is discussed.\n");
            c.append("Figure 1 shows the trend.\n");
            if (i % 4 != 0) c.append("References\n[1] Author 2021. doi:10.1000/abc").append(i).append("\n");
            c.append("Published in the Journal of Criminology.\n");
            out.add(new SourceResult("paper-" + i, titles[i], c.toString()));
        }
        return out;
    }

    private static void installLookAndFeel() {
        // Same theme as production, so captured screenshots match the real app.
        ThemeSetup.install();
    }
}
