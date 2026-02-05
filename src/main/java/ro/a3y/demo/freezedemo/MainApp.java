package ro.a3y.demo.freezedemo;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.BufferedInputStream;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public class MainApp extends Application {

    private final Label status = new Label("Ready.");
    private final ProgressIndicator progress = new ProgressIndicator();

    @Override
    public void start(Stage stage) {
        progress.setVisible(false);

        final Button freezeBtn = new Button("Trigger UI Freeze (bad)");
        freezeBtn.setOnAction(e -> triggerFreezeOnFxThread());

        Button okBtn = new Button("Non-blocking version (good)");
        okBtn.setOnAction(e -> runNonBlocking());

        final TextArea log = new TextArea();
        log.setEditable(false);
        log.setPrefRowCount(10);

        final VBox root = new VBox(10, freezeBtn, okBtn, progress, status, log);
        root.setPadding(new Insets(12));

        // Tiny "heartbeat" to show responsiveness (updates label every 200ms).
        startHeartbeat(log);

        stage.setTitle("JavaFX UI Freeze Demo");
        stage.setScene(new Scene(root, 640, 420));
        stage.show();
    }

    /**
     * BAD: blocks JavaFX Application Thread with network + parsing + busy loop.
     * This will freeze UI (no repaint / no input).
     */
    private void triggerFreezeOnFxThread() {
        status.setText("Running blocking operation on FX thread... (UI will freeze)");
        progress.setVisible(true);

        // Simulate a realistic "bad handler": network read + CPU work directly in event handler.
        try {
            final byte[] data = downloadSomeBytesBlocking(Duration.ofSeconds(8));
            final int checksum = expensiveCpuWork(data);
            status.setText("Done (bad). checksum=" + checksum);
        } catch (Exception ex) {
            status.setText("Error: " + ex.getClass().getSimpleName() + " - " + ex.getMessage());
        } finally {
            progress.setVisible(false);
        }
    }

    /**
     * GOOD: does work in background thread and updates UI on FX thread.
     */
    private void runNonBlocking() {
        status.setText("Running async operation in background... (UI should stay responsive)");
        progress.setVisible(true);

        final Thread worker = new Thread(() -> {
            try {
                final byte[] data = downloadSomeBytesBlocking(Duration.ofSeconds(8));
                final int checksum = expensiveCpuWork(data);

                Platform.runLater(() -> status.setText("Done (good). checksum=" + checksum));
            } catch (Exception ex) {
                Platform.runLater(() -> status.setText("Error: " + ex.getClass().getSimpleName() + " - " + ex.getMessage()));
            } finally {
                Platform.runLater(() -> progress.setVisible(false));
            }
        }, "worker-download-and-parse");

        worker.setDaemon(true);
        worker.start();
    }

    private byte[] downloadSomeBytesBlocking(Duration maxTime) throws Exception {
        // Any stable URL works. Using example.com to avoid huge downloads.
        final URL url = new URI("https://github.com/a-draghici/javafx-freeze-demo/tree/main").toURL();
        final long deadline = System.nanoTime() + maxTime.toNanos();

        try (BufferedInputStream in = new BufferedInputStream(url.openStream())) {
            final byte[] buf = new byte[64 * 1024];
            int total = 0;
            final byte[] out = new byte[256 * 1024];

            while (System.nanoTime() < deadline) {
                final int n = in.read(buf);
                if (n < 0) break;

                // Copy into output buffer (keeps CPU + allocations moderate).
                final int copy = Math.min(n, out.length - total);
                if (copy <= 0) break;
                System.arraycopy(buf, 0, out, total, copy);
                total += copy;

                // Intentionally slow down to make freeze visible.
                Thread.sleep(50);
            }

            // Return slice (simulate "payload")
            final byte[] result = new byte[total];
            System.arraycopy(out, 0, result, 0, total);
            return result;
        }
    }

    private int expensiveCpuWork(byte[] data) {
        // Parse-ish: decode to string and compute a checksum with an intentional busy loop.
        final String s = new String(data, StandardCharsets.UTF_8);

        int checksum = 0;
        for (int i = 0; i < s.length(); i++) {
            checksum = 31 * checksum + s.charAt(i);
        }

        // Busy loop ~1–2 seconds depending on CPU (makes JFR show hotspot on FX thread)
        final long end = System.nanoTime() + Duration.ofSeconds(2).toNanos();
        while (System.nanoTime() < end) {
            checksum ^= (checksum << 1);
        }
        return checksum;
    }

    private void startHeartbeat(TextArea log) {
        final Thread t = new Thread(() -> {
            int tick = 0;
            final String[] prevStatusLog = {""};
            while (true) {
                final int current = ++tick;
                Platform.runLater(() -> {
                    // During freeze, this won't update.
                    final String statusLog = status.getText().split(" \\|")[0];
                    if (!statusLog.equals(prevStatusLog[0])) {
                        log.appendText(statusLog + "\n");
                        prevStatusLog[0] = statusLog;
                    }
                    status.setText(status.getText().split(" \\|")[0] + " | tick=" + current);
                });
                try {
                    Thread.sleep(200);
                } catch (InterruptedException ignored) {
                }
            }
        }, "ui-heartbeat");
        t.setDaemon(true);
        t.start();
    }

    public static void main(String[] args) {
        launch(args);
    }
}

