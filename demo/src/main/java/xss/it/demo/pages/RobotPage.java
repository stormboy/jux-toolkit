/*
 * Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
 *
 * This file is part of Jux Toolkit.
 *
 * Jux Toolkit is dual-licensed:
 *   - AGPL-3.0 for open-source use (see LICENSE)
 *   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
 *
 * Unless you have a commercial license, you must comply with the AGPL-3.0.
 */

package xss.it.demo.pages;

import xss.it.jux.core.annotation.Component;
import xss.it.jux.dom.Document;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.component.JuxComponent;
import xss.it.jux.dom.event.MouseEvent;
import xss.it.jux.robot.Color;
import xss.it.jux.robot.GlobalHotkey;
import xss.it.jux.robot.HotkeyListener;
import xss.it.jux.robot.KeyCode;
import xss.it.jux.robot.Modifier;
import xss.it.jux.robot.MouseButton;
import xss.it.jux.robot.MouseCaptureBox;
import xss.it.jux.robot.MousePosition;
import xss.it.jux.robot.Robot;
import xss.it.jux.robot.ScreenCapture;
import xss.it.jux.robot.ScreenInfo;
import xss.it.jux.ui.Platform;
import xss.it.jux.ui.gui.Window;
import xss.it.jux.ui.gui.events.WindowEvent;
import xss.it.jux.ui.ipc.IpcResponse;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Demonstrates the jux-robot module: desktop automation via Rust FFI.
 *
 * <p>Opens a separate Robot Tool window for live mouse tracking, pixel color
 * sampling, and screen capture. The main page provides mouse control, keyboard
 * simulation, and screen capture buttons.</p>
 *
 * @author XDSSWAR
 * Created on 04/02/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/robot.html")
public class RobotPage extends JuxComponent {

    /** The primary window reference. */
    private final Window primaryWindow;

    /** The robot instance — lazily created on first use. */
    private Robot robot;

    /** The secondary Robot Tool window (null if not open). */
    private volatile Window toolWindow;

    /** Whether live mouse tracking is active in the tool window. */
    private final AtomicBoolean tracking = new AtomicBoolean(false);

    /** The latest screen capture (for save operations in tool window). */
    private volatile ScreenCapture lastCapture;

    /** The magnifier window (null if not open). */
    private volatile Window magnifierWindow;

    /** The magnifier capture box. */
    private volatile MouseCaptureBox captureBox;

    /** The currently registered global hotkey (null if none). */
    private volatile GlobalHotkey activeHotkey;

    /** Press counter for the global hotkey demo. */
    private final java.util.concurrent.atomic.AtomicInteger hotkeyPressCount =
            new java.util.concurrent.atomic.AtomicInteger(0);

    /** Counter for log entries. */
    private int logCounter = 0;

    /**
     * Creates a RobotPage with a reference to the primary window.
     *
     * @param window the primary window
     */
    public RobotPage(Window window) {
        this.primaryWindow = window;
    }

    /**
     * Returns the robot instance, creating it lazily.
     */
    private Robot robot() {
        if (robot == null) {
            robot = Robot.create();
        }
        return robot;
    }

    @Override
    protected void onMount(Element root, Document document) {
        Element logArea = document.byId("robot-log");

        // Show monitor info immediately
        displayMonitorInfo(document);

        // ── Tool Window ─────────────────────────────────────────
        document.byId("robot-open-tool").addEventHandler(MouseEvent.CLICK, e ->
                openToolWindow(document, logArea));

        document.byId("robot-open-magnifier").addEventHandler(MouseEvent.CLICK, e ->
                openMagnifierWindow(document, logArea));

        // ── Screen Capture from main page ───────────────────────
        document.byId("robot-capture-full").addEventHandler(MouseEvent.CLICK, e ->
                Thread.ofVirtual().start(() -> {
                    try {
                        ScreenCapture capture = robot().captureScreen();
                        lastCapture = capture;
                        String label = "Full screen: " + capture.width() + "x" + capture.height();
                        showCapturePreview(document, capture, label);
                        Platform.runLater(() -> appendLog(logArea, label));
                    } catch (Exception ex) {
                        Platform.runLater(() ->
                                appendLog(logArea, "Capture failed: " + ex.getMessage()));
                    }
                }));

        document.byId("robot-capture-region").addEventHandler(MouseEvent.CLICK, e ->
                Thread.ofVirtual().start(() -> {
                    try {
                        MousePosition pos = robot().mousePosition();
                        ScreenCapture capture = robot().captureRegion(
                                pos.x() - 100, pos.y() - 100, 200, 200);
                        lastCapture = capture;
                        String label = "Region: " + capture.width() + "x" + capture.height()
                                + " at (" + (pos.x() - 100) + ", " + (pos.y() - 100) + ")";
                        showCapturePreview(document, capture, label);
                        Platform.runLater(() -> appendLog(logArea, label));
                    } catch (Exception ex) {
                        Platform.runLater(() ->
                                appendLog(logArea, "Region capture failed: " + ex.getMessage()));
                    }
                }));

        // Save button — saves the last capture to Desktop
        document.byId("robot-save-capture").addEventHandler(MouseEvent.CLICK, e ->
                Thread.ofVirtual().start(() -> {
                    if (lastCapture == null) return;
                    try {
                        Path desktop = Path.of(System.getProperty("user.home"), "Desktop");
                        Path path = desktop.resolve("jux-screenshot-" + System.currentTimeMillis() + ".png");
                        lastCapture.saveAsPng(path);
                        Platform.runLater(() ->
                                appendLog(logArea, "Saved: " + path.getFileName()));
                    } catch (Exception ex) {
                        Platform.runLater(() ->
                                appendLog(logArea, "Save failed: " + ex.getMessage()));
                    }
                }));

        // Close preview button
        document.byId("robot-capture-close").addEventHandler(MouseEvent.CLICK, e -> {
            document.byId("robot-capture-preview").setStyle("display", "none");
            document.byId("robot-save-capture").setStyle("display", "none");
        });

        // ── Mouse Controls ──────────────────────────────────────
        document.byId("robot-move-btn").addEventHandler(MouseEvent.CLICK, e ->
                Thread.ofVirtual().start(() -> {
                    int x = parseIntSafe(document.byId("robot-move-x").evaluate("el.value"), 500);
                    int y = parseIntSafe(document.byId("robot-move-y").evaluate("el.value"), 300);
                    robot().mouseMove(x, y);
                    Platform.runLater(() -> appendLog(logArea, "Mouse moved to (" + x + ", " + y + ")"));
                }));

        document.byId("robot-smooth-btn").addEventHandler(MouseEvent.CLICK, e ->
                Thread.ofVirtual().start(() -> {
                    int x = parseIntSafe(document.byId("robot-move-x").evaluate("el.value"), 500);
                    int y = parseIntSafe(document.byId("robot-move-y").evaluate("el.value"), 300);
                    int ms = parseIntSafe(document.byId("robot-smooth-ms").evaluate("el.value"), 500);
                    robot().mouseMoveSmoothly(x, y, Duration.ofMillis(ms));
                    Platform.runLater(() -> appendLog(logArea, "Smooth moved to (" + x + ", " + y + ") in " + ms + "ms"));
                }));

        document.byId("robot-click-left").addEventHandler(MouseEvent.CLICK, e ->
                Thread.ofVirtual().start(() -> {
                    robot().mouseClick(MouseButton.LEFT);
                    Platform.runLater(() -> appendLog(logArea, "Left click"));
                }));

        document.byId("robot-click-right").addEventHandler(MouseEvent.CLICK, e ->
                Thread.ofVirtual().start(() -> {
                    robot().mouseClick(MouseButton.RIGHT);
                    Platform.runLater(() -> appendLog(logArea, "Right click"));
                }));

        document.byId("robot-click-middle").addEventHandler(MouseEvent.CLICK, e ->
                Thread.ofVirtual().start(() -> {
                    robot().mouseClick(MouseButton.MIDDLE);
                    Platform.runLater(() -> appendLog(logArea, "Middle click"));
                }));

        document.byId("robot-dbl-click").addEventHandler(MouseEvent.CLICK, e ->
                Thread.ofVirtual().start(() -> {
                    robot().mouseDoubleClick(MouseButton.LEFT);
                    Platform.runLater(() -> appendLog(logArea, "Double click"));
                }));

        document.byId("robot-scroll-up").addEventHandler(MouseEvent.CLICK, e ->
                Thread.ofVirtual().start(() -> {
                    robot().mouseScroll(0, -3);
                    Platform.runLater(() -> appendLog(logArea, "Scrolled up"));
                }));

        document.byId("robot-scroll-down").addEventHandler(MouseEvent.CLICK, e ->
                Thread.ofVirtual().start(() -> {
                    robot().mouseScroll(0, 3);
                    Platform.runLater(() -> appendLog(logArea, "Scrolled down"));
                }));

        // ── Keyboard Controls ───────────────────────────────────
        document.byId("robot-type-btn").addEventHandler(MouseEvent.CLICK, e ->
                Thread.ofVirtual().start(() -> {
                    String text = document.byId("robot-text-input").evaluate("el.value");
                    if (text != null && !text.isEmpty()) {
                        robot().typeText(text);
                        Platform.runLater(() -> appendLog(logArea, "Typed: \"" + truncate(text, 40) + "\""));
                    }
                }));

        document.byId("robot-key-enter").addEventHandler(MouseEvent.CLICK, e ->
                Thread.ofVirtual().start(() -> { robot().keyType(KeyCode.ENTER); Platform.runLater(() -> appendLog(logArea, "Key: Enter")); }));
        document.byId("robot-key-tab").addEventHandler(MouseEvent.CLICK, e ->
                Thread.ofVirtual().start(() -> { robot().keyType(KeyCode.TAB); Platform.runLater(() -> appendLog(logArea, "Key: Tab")); }));
        document.byId("robot-key-esc").addEventHandler(MouseEvent.CLICK, e ->
                Thread.ofVirtual().start(() -> { robot().keyType(KeyCode.ESCAPE); Platform.runLater(() -> appendLog(logArea, "Key: Escape")); }));
        document.byId("robot-key-space").addEventHandler(MouseEvent.CLICK, e ->
                Thread.ofVirtual().start(() -> { robot().keyType(KeyCode.SPACE); Platform.runLater(() -> appendLog(logArea, "Key: Space")); }));

        document.byId("robot-key-ctrl-a").addEventHandler(MouseEvent.CLICK, e ->
                Thread.ofVirtual().start(() -> {
                    robot().keyPress(KeyCode.CONTROL_LEFT);
                    robot().keyType(KeyCode.A);
                    robot().keyRelease(KeyCode.CONTROL_LEFT);
                    Platform.runLater(() -> appendLog(logArea, "Key: Ctrl+A"));
                }));
        document.byId("robot-key-ctrl-c").addEventHandler(MouseEvent.CLICK, e ->
                Thread.ofVirtual().start(() -> {
                    robot().keyPress(KeyCode.CONTROL_LEFT);
                    robot().keyType(KeyCode.C);
                    robot().keyRelease(KeyCode.CONTROL_LEFT);
                    Platform.runLater(() -> appendLog(logArea, "Key: Ctrl+C"));
                }));
        document.byId("robot-key-ctrl-v").addEventHandler(MouseEvent.CLICK, e ->
                Thread.ofVirtual().start(() -> {
                    robot().keyPress(KeyCode.CONTROL_LEFT);
                    robot().keyType(KeyCode.V);
                    robot().keyRelease(KeyCode.CONTROL_LEFT);
                    Platform.runLater(() -> appendLog(logArea, "Key: Ctrl+V"));
                }));

        // ── Global Hotkey Controls ───────────────────────────────
        document.byId("robot-hotkey-register").addEventHandler(MouseEvent.CLICK, e -> {
            if (activeHotkey != null) {
                appendLog(logArea, "Hotkey already registered");
                return;
            }
            try {
                activeHotkey = GlobalHotkey.register(KeyCode.X, () -> {
                    int count = hotkeyPressCount.incrementAndGet();
                    Platform.runLater(() -> {
                        document().ifPresent(doc -> {
                            doc.byId("robot-hotkey-count").setInnerText("Press count: " + count);
                            appendLog(logArea, "Global hotkey Alt+X pressed! (#" + count + ")");
                        });
                    });
                }, Modifier.ALT);

                document.byId("robot-hotkey-indicator").setStyle("background", "#4ade80");
                document.byId("robot-hotkey-status").setInnerText("Alt+X registered (works globally!)");
                document.byId("robot-hotkey-register").setAttribute("disabled", "true");
                document.byId("robot-hotkey-unregister").removeAttribute("disabled");
                appendLog(logArea, "Global hotkey Alt+X registered");
            } catch (Exception ex) {
                appendLog(logArea, "Hotkey register failed: " + ex.getMessage());
            }
        });

        document.byId("robot-hotkey-unregister").addEventHandler(MouseEvent.CLICK, e -> {
            if (activeHotkey == null) return;
            activeHotkey.close();
            activeHotkey = null;
            hotkeyPressCount.set(0);
            document.byId("robot-hotkey-indicator").setStyle("background", "#4b5563");
            document.byId("robot-hotkey-status").setInnerText("Not registered");
            document.byId("robot-hotkey-count").setInnerText("Press count: 0");
            document.byId("robot-hotkey-register").removeAttribute("disabled");
            document.byId("robot-hotkey-unregister").setAttribute("disabled", "true");
            appendLog(logArea, "Global hotkey unregistered");
        });

        appendLog(logArea, "Robot demo ready. Open the tool window for live tracking!");
    }

    // ── Tool Window ─────────────────────────────────────────────

    /**
     * Opens the Robot Tool secondary window with live tracking, capture, and monitor info.
     */
    private void openToolWindow(Document document, Element logArea) {
        if (toolWindow != null) {
            appendLog(logArea, "Tool window already open");
            return;
        }

        Thread.ofVirtual().name("robot-tool-thread").start(() -> {
            Window win = new Window();
            win.setOwner(primaryWindow);
            win.setTitle("Robot Tool");
            win.setSize(520, 780);
            win.initWebView(true);
            win.center();
            toolWindow = win;

            win.loadHtml(loadHtmlResource("/showcase-web/pages/mw-robot-tool.html"));

            // ── IPC Commands for Tool Window ────────────────────
            win.command("robot-sample", msg -> {
                try {
                    MousePosition pos = robot().mousePosition();
                    Color c = robot().pixelColor(pos.x(), pos.y());
                    return IpcResponse.Ok.raw("{\"x\":" + pos.x() + ",\"y\":" + pos.y()
                            + ",\"r\":" + c.red() + ",\"g\":" + c.green()
                            + ",\"b\":" + c.blue() + ",\"a\":" + c.alpha()
                            + ",\"hex\":\"" + c.toHexRgb() + "\"}");
                } catch (Exception ex) {
                    return IpcResponse.error(ex.getMessage());
                }
            });

            win.command("robot-capture", msg -> {
                try {
                    String type = msg.get("type", String.class);
                    ScreenCapture capture;
                    if ("region".equals(type)) {
                        MousePosition pos = robot().mousePosition();
                        capture = robot().captureRegion(
                                Math.max(0, pos.x() - 200), Math.max(0, pos.y() - 150), 400, 300);
                    } else {
                        capture = robot().captureScreen();
                    }
                    lastCapture = capture;

                    // Encode as base64 PNG for display in the webview
                    Path temp = Files.createTempFile("jux-robot-", ".png");
                    capture.saveAsPng(temp);
                    byte[] pngBytes = Files.readAllBytes(temp);
                    Files.delete(temp);
                    String base64 = Base64.getEncoder().encodeToString(pngBytes);

                    return IpcResponse.Ok.raw("{\"width\":" + capture.width()
                            + ",\"height\":" + capture.height()
                            + ",\"base64\":\"" + base64 + "\"}");
                } catch (Exception ex) {
                    return IpcResponse.error(ex.getMessage());
                }
            });

            win.command("robot-save", msg -> {
                try {
                    if (lastCapture == null) {
                        return IpcResponse.error("No capture to save");
                    }
                    String format = msg.get("format", String.class);
                    Path desktop = Path.of(System.getProperty("user.home"), "Desktop");
                    String filename = "jux-screenshot-" + System.currentTimeMillis();
                    Path path;
                    switch (format) {
                        case "jpeg" -> {
                            path = desktop.resolve(filename + ".jpg");
                            lastCapture.saveAsJpeg(path, 90);
                        }
                        default -> {
                            path = desktop.resolve(filename + ".png");
                            lastCapture.saveAsPng(path);
                        }
                    }
                    return IpcResponse.ok("Saved to " + path.toAbsolutePath());
                } catch (Exception ex) {
                    return IpcResponse.error(ex.getMessage());
                }
            });

            win.command("robot-monitors", msg -> {
                try {
                    List<ScreenInfo> screens = robot().screens();
                    StringBuilder sb = new StringBuilder("[");
                    for (int i = 0; i < screens.size(); i++) {
                        ScreenInfo s = screens.get(i);
                        if (i > 0) sb.append(",");
                        sb.append("{\"index\":").append(s.index())
                                .append(",\"x\":").append(s.x())
                                .append(",\"y\":").append(s.y())
                                .append(",\"w\":").append(s.width())
                                .append(",\"h\":").append(s.height())
                                .append(",\"scale\":").append(s.scaleFactor())
                                .append(",\"primary\":").append(s.primary())
                                .append("}");
                    }
                    sb.append("]");
                    return IpcResponse.Ok.raw(sb.toString());
                } catch (Exception ex) {
                    return IpcResponse.error(ex.getMessage());
                }
            });

            win.command("robot-toggle-tracking", msg -> {
                boolean wasTracking = tracking.getAndSet(!tracking.get());
                if (!wasTracking) {
                    // Start tracking loop
                    Thread.ofVirtual().name("robot-tracker").start(() -> runTrackingLoop(win));
                }
                return IpcResponse.ok(!wasTracking ? "started" : "stopped");
            });

            // Window lifecycle
            win.addEventHandler(WindowEvent.WINDOW_SHOWN, e -> {
                // Populate monitors directly from Java (no IPC round-trip)
                Thread.ofVirtual().start(() -> {
                    try {
                        List<ScreenInfo> screens = robot().screens();
                        StringBuilder html = new StringBuilder();
                        for (ScreenInfo s : screens) {
                            html.append("<div>Monitor ").append(s.index())
                                    .append(": ").append(s.width()).append("x").append(s.height())
                                    .append(" at (").append(s.x()).append(",").append(s.y()).append(")")
                                    .append(" scale=").append(s.scaleFactor())
                                    .append(s.primary() ? " [primary]" : "")
                                    .append("</div>");
                        }
                        String content = html.length() > 0 ? html.toString() : "No monitors found";
                        Platform.runLater(() ->
                                win.getDocument().executeScript(
                                        "document.getElementById('rt-monitors').innerHTML='"
                                                + content.replace("'", "\\'") + "';"));
                    } catch (Exception ex) {
                        Platform.runLater(() ->
                                win.getDocument().executeScript(
                                        "document.getElementById('rt-monitors').innerHTML='Error: "
                                                + ex.getMessage().replace("'", "\\'") + "';"));
                    }
                });
                // Wire up buttons via JS
                win.getDocument().executeScript(setupToolWindowJs());
            });

            win.addEventHandler(WindowEvent.WINDOW_HIDDEN, e -> {
                tracking.set(false);
                toolWindow = null;
                Platform.runLater(() -> appendLog(logArea, "Tool window closed"));
            });

            Platform.runLater(() -> appendLog(logArea, "Tool window opened"));
            win.show();
        });
    }

    /**
     * Runs the live mouse tracking loop, updating the tool window's display.
     */
    private void runTrackingLoop(Window win) {
        while (tracking.get() && toolWindow != null) {
            try {
                MousePosition pos = robot().mousePosition();

                // Try to get pixel color — may fail if cursor is between monitors
                Color c = null;
                String hex = null;
                try {
                    c = robot().pixelColor(pos.x(), pos.y());
                    hex = c.toHexRgb();
                } catch (Exception ignored) {
                    // Cursor may be on a monitor edge or transitioning — skip color this frame
                }

                // Update tool window position (always works)
                StringBuilder js = new StringBuilder();
                js.append("document.getElementById('rt-pos').textContent='")
                        .append(pos.x()).append(" , ").append(pos.y()).append("';");

                if (c != null) {
                    js.append("document.getElementById('rt-color').textContent='").append(hex).append("';");
                    js.append("document.getElementById('rt-color-preview').style.background='").append(hex).append("';");
                    js.append("document.getElementById('rt-r').textContent='R: ").append(c.red()).append("';");
                    js.append("document.getElementById('rt-g').textContent='G: ").append(c.green()).append("';");
                    js.append("document.getElementById('rt-b').textContent='B: ").append(c.blue()).append("';");
                    js.append("document.getElementById('rt-a').textContent='A: ").append(c.alpha()).append("';");
                }

                win.getDocument().executeScript(js.toString());

                // Also update main page info
                final String displayHex = hex;
                document().ifPresent(doc -> {
                    doc.byId("robot-mouse-pos").setInnerText(pos.x() + " , " + pos.y());
                    if (displayHex != null) {
                        doc.byId("robot-pixel-hex").setInnerText(displayHex);
                        doc.byId("robot-pixel-swatch").setStyle("background", displayHex);
                    }
                });

                Thread.sleep(50); // ~20 fps
            } catch (InterruptedException e) {
                break;
            } catch (Exception e) {
                if (!tracking.get()) break;
                // Non-fatal — keep tracking (window may have been briefly unavailable)
                try { Thread.sleep(100); } catch (InterruptedException ie) { break; }
            }
        }
    }

    /**
     * Returns the JS code that wires up the tool window's buttons.
     */
    private static String setupToolWindowJs() {
        return """
                (function(){
                    // Toggle tracking
                    document.getElementById('rt-toggle-tracking').addEventListener('click', function(){
                        __jux.invoke('robot-toggle-tracking').then(r=>{
                            this.textContent = r === 'started' ? 'Stop Tracking' : 'Start Tracking';
                            this.classList.toggle('btn-primary', r !== 'started');
                            let log = document.getElementById('rt-log');
                            log.innerHTML += '<div><span class="time">[' + new Date().toLocaleTimeString() + ']</span> Tracking ' + r + '</div>';
                            log.scrollTop = log.scrollHeight;
                        });
                    });

                    // Sample once
                    document.getElementById('rt-sample-once').addEventListener('click', function(){
                        __jux.invoke('robot-sample').then(r=>{
                            document.getElementById('rt-pos').textContent = r.x + ' , ' + r.y;
                            document.getElementById('rt-color').textContent = r.hex;
                            document.getElementById('rt-color-preview').style.background = r.hex;
                            document.getElementById('rt-r').textContent = 'R: ' + r.r;
                            document.getElementById('rt-g').textContent = 'G: ' + r.g;
                            document.getElementById('rt-b').textContent = 'B: ' + r.b;
                            document.getElementById('rt-a').textContent = 'A: ' + r.a;
                            let log = document.getElementById('rt-log');
                            log.innerHTML += '<div><span class="time">[' + new Date().toLocaleTimeString() + ']</span> Sampled (' + r.x + ',' + r.y + ') = ' + r.hex + '</div>';
                            log.scrollTop = log.scrollHeight;
                        });
                    });

                    // Capture full
                    document.getElementById('rt-capture-full').addEventListener('click', function(){
                        __jux.invoke('robot-capture', {type:'full'}).then(r=>{
                            document.getElementById('rt-screenshot-area').innerHTML = '<img src="data:image/png;base64,' + r.base64 + '"/>';
                            document.getElementById('rt-capture-info').textContent = 'Full screen: ' + r.width + 'x' + r.height;
                            let log = document.getElementById('rt-log');
                            log.innerHTML += '<div><span class="time">[' + new Date().toLocaleTimeString() + ']</span> Captured full screen ' + r.width + 'x' + r.height + '</div>';
                            log.scrollTop = log.scrollHeight;
                        }).catch(e=>{
                            document.getElementById('rt-capture-info').textContent = 'Error: ' + e;
                        });
                    });

                    // Capture region
                    document.getElementById('rt-capture-region').addEventListener('click', function(){
                        __jux.invoke('robot-capture', {type:'region'}).then(r=>{
                            document.getElementById('rt-screenshot-area').innerHTML = '<img src="data:image/png;base64,' + r.base64 + '"/>';
                            document.getElementById('rt-capture-info').textContent = 'Region: ' + r.width + 'x' + r.height;
                            let log = document.getElementById('rt-log');
                            log.innerHTML += '<div><span class="time">[' + new Date().toLocaleTimeString() + ']</span> Captured region ' + r.width + 'x' + r.height + '</div>';
                            log.scrollTop = log.scrollHeight;
                        }).catch(e=>{
                            document.getElementById('rt-capture-info').textContent = 'Error: ' + e;
                        });
                    });

                    // Save
                    document.getElementById('rt-save-png').addEventListener('click', function(){
                        __jux.invoke('robot-save', {format:'png'}).then(r=>{
                            let log = document.getElementById('rt-log');
                            log.innerHTML += '<div><span class="time">[' + new Date().toLocaleTimeString() + ']</span> ' + r + '</div>';
                            log.scrollTop = log.scrollHeight;
                        }).catch(e=>{
                            let log = document.getElementById('rt-log');
                            log.innerHTML += '<div style="color:#f87171"><span class="time">[' + new Date().toLocaleTimeString() + ']</span> ' + e + '</div>';
                            log.scrollTop = log.scrollHeight;
                        });
                    });
                    document.getElementById('rt-save-jpeg').addEventListener('click', function(){
                        __jux.invoke('robot-save', {format:'jpeg'}).then(r=>{
                            let log = document.getElementById('rt-log');
                            log.innerHTML += '<div><span class="time">[' + new Date().toLocaleTimeString() + ']</span> ' + r + '</div>';
                            log.scrollTop = log.scrollHeight;
                        }).catch(e=>{
                            let log = document.getElementById('rt-log');
                            log.innerHTML += '<div style="color:#f87171"><span class="time">[' + new Date().toLocaleTimeString() + ']</span> ' + e + '</div>';
                            log.scrollTop = log.scrollHeight;
                        });
                    });
                })();
                """;
    }

    // ── Magnifier Window ─────────────────────────────────────────

    /**
     * Opens the Magnifier window: a live zoomed view of the screen area
     * centered on the mouse cursor, using {@link MouseCaptureBox}.
     */
    private void openMagnifierWindow(Document document, Element logArea) {
        if (magnifierWindow != null) {
            appendLog(logArea, "Magnifier already open");
            return;
        }

        Thread.ofVirtual().name("magnifier-thread").start(() -> {
            Window win = new Window();
            win.setOwner(primaryWindow);
            win.setTitle("Magnifier");
            win.setSize(420, 480);
            win.initWebView(true);
            win.center();
            magnifierWindow = win;

            win.loadHtml(loadHtmlResource("/showcase-web/pages/mw-magnifier.html"));

            // ── Start capture from Java (no IPC round-trip needed) ──
            win.addEventHandler(WindowEvent.WINDOW_SHOWN, e ->
                    startMagnifierCapture(win, 80, 20));

            // Reconfigure via IPC when user changes settings
            win.command("mag-restart", msg -> {
                int size = msg.get("size", Integer.class);
                int fps = msg.get("fps", Integer.class);
                startMagnifierCapture(win, size, fps);
                return IpcResponse.ok("restarted");
            });

            // Wire up config change listeners on shown
            win.addEventHandler(WindowEvent.WINDOW_SHOWN, e ->
                    win.getDocument().executeScript("""
                        (function(){
                            ['mag-size', 'mag-fps'].forEach(function(id){
                                document.getElementById(id).addEventListener('change', function(){
                                    var size = parseInt(document.getElementById('mag-size').value) || 80;
                                    var fps = parseInt(document.getElementById('mag-fps').value) || 20;
                                    __jux.invoke('mag-restart', {size: size, fps: fps});
                                });
                            });
                        })();
                        """));

            // Cleanup on close
            win.addEventHandler(WindowEvent.WINDOW_HIDDEN, e -> {
                if (captureBox != null) {
                    captureBox.stop();
                    captureBox = null;
                }
                magnifierWindow = null;
                Platform.runLater(() -> appendLog(logArea, "Magnifier closed"));
            });

            Platform.runLater(() -> appendLog(logArea, "Magnifier opened"));
            win.show();
        });
    }

    /**
     * Starts (or restarts) the magnifier capture loop with the given settings.
     * Uses PNG encoding for high-quality image feed.
     */
    private void startMagnifierCapture(Window win, int size, int fps) {
        // Stop previous if running
        if (captureBox != null) {
            captureBox.stop();
        }

        captureBox = MouseCaptureBox.builder()
                .captureSize(size, size)
                .frameRate(fps)
                .build();

        captureBox.start(robot(), (frame, error) -> {
            if (magnifierWindow == null) return;
            if (frame != null) {
                try {
                    // PNG encoding — high quality, compact, browser-native scaling
                    String pngBase64 = frame.toBase64Png();
                    MousePosition pos = frame.cursorPosition();
                    Color c = frame.centerColor();
                    String hex = c != null ? c.toHexRgb() : "";
                    int r = c != null ? c.red() : 0;
                    int g = c != null ? c.green() : 0;
                    int b = c != null ? c.blue() : 0;

                    String js = "__magFrame('" + pngBase64 + "',"
                            + pos.x() + "," + pos.y()
                            + ",'" + hex + "'," + r + "," + g + "," + b + ");";
                    win.getDocument().executeScript(js);
                } catch (Exception ignored) {
                    // Window may have closed mid-frame
                }
            }
        });

        // Update status label
        try {
            win.getDocument().executeScript(
                    "document.getElementById('mag-status').textContent='Running';"
                            + "document.getElementById('mag-status').style.color='#4ade80';");
        } catch (Exception ignored) {}
    }

    // ── Helpers ──────────────────────────────────────────────────

    /**
     * Displays monitor info in the main page's monitors card.
     */
    /**
     * Shows the capture preview panel with the given screenshot as a PNG data URL.
     */
    private void showCapturePreview(Document document, ScreenCapture capture, String label) {
        String pngBase64 = Base64.getEncoder().encodeToString(capture.toPngBytes());
        Platform.runLater(() -> {
            document.byId("robot-capture-img").setAttribute("src",
                    "data:image/png;base64," + pngBase64);
            document.byId("robot-capture-label").setInnerText(label);
            document.byId("robot-capture-preview").setStyle("display", "block");
            document.byId("robot-save-capture").setStyle("display", "inline-flex");
        });
    }

    private void displayMonitorInfo(Document document) {
        Thread.ofVirtual().start(() -> {
            try {
                List<ScreenInfo> screens = robot().screens();
                StringBuilder sb = new StringBuilder();
                for (ScreenInfo s : screens) {
                    if (!sb.isEmpty()) sb.append(" | ");
                    sb.append("#").append(s.index()).append(": ")
                            .append(s.width()).append("x").append(s.height());
                    if (s.primary()) sb.append(" (primary)");
                }
                String info = sb.toString();
                Platform.runLater(() -> document.byId("robot-monitors").setInnerText(info));
            } catch (Exception ex) {
                Platform.runLater(() ->
                        document.byId("robot-monitors").setInnerText("Error: " + ex.getMessage()));
            }
        });
    }

    /**
     * Appends a log entry to the log area.
     */
    private void appendLog(Element logArea, String message) {
        document().ifPresent(doc -> {
            logCounter++;
            logArea.appendHtml(
                    doc.create("div").className("log-entry").children(
                            doc.create("span").className("log-time").text("[" + logCounter + "]"),
                            doc.create("span").text(" " + message)
                    )
            );
        });
    }

    /**
     * Parses an integer from a string, returning a default on failure.
     */
    private static int parseIntSafe(String s, int defaultVal) {
        try {
            return Integer.parseInt(s.strip());
        } catch (Exception e) {
            return defaultVal;
        }
    }

    /**
     * Truncates a string to the given max length.
     */
    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }

    /**
     * Loads an HTML resource file as a string.
     */
    private static String loadHtmlResource(String path) {
        try (InputStream in = RobotPage.class.getResourceAsStream(path)) {
            if (in == null) {
                return "<html><body style='background:#0a0a12;color:#e2e8f0;padding:24px;font-family:sans-serif'>"
                        + "<h1>Resource not found</h1><p>" + path + "</p></body></html>";
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "<html><body style='background:#0a0a12;color:#e2e8f0;padding:24px'>"
                    + "<h1>Error</h1><p>" + e.getMessage() + "</p></body></html>";
        }
    }
}
