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

import xss.it.jux.base.collections.ListChangeListener;
import xss.it.jux.core.annotation.Component;
import xss.it.jux.dom.Document;
import xss.it.jux.dom.Element;
import xss.it.jux.dom.component.JuxComponent;
import xss.it.jux.dom.event.MouseEvent;
import xss.it.jux.net.RequestDecision;
import xss.it.jux.ui.Platform;
import xss.it.jux.ui.gui.Window;
import xss.it.jux.ui.gui.events.WindowEvent;
import xss.it.jux.ui.ipc.IpcResponse;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.management.ManagementFactory;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Demonstrates multi-window support: opening, tracking, and managing
 * multiple independent secondary windows from the primary window.
 *
 * <p>Each secondary window has its own webview, event loop thread,
 * and lifecycle. Windows are tracked via {@link Window#getWindows()}.</p>
 *
 * @author XDSSWAR
 * Created on 04/01/2026
 * Project: jux-toolkit
 */
@Component(path = "pages/multi-window.html")
public class MultiWindowPage extends JuxComponent {

    /** The primary window reference. */
    private final Window primaryWindow;

    /** Counter for log entries. */
    private int logCounter = 0;

    /** Counter for naming windows. */
    private int windowCounter = 0;

    /** Whether the ad-blocker is enabled for new remote-URL windows. Volatile for visibility across virtual threads. */
    private volatile boolean adBlockEnabled = true;

    /**
     * Creates a MultiWindowPage with a reference to the primary window.
     *
     * @param window the primary window
     */
    public MultiWindowPage(Window window) {
        this.primaryWindow = window;
    }

    @Override
    protected void onMount(Element root, Document document) {
        Element logArea = document.byId("mw-log");

        // Wire up the three window launch buttons
        document.byId("mw-open-system").addEventHandler(MouseEvent.CLICK, e ->
                openSystemInfoWindow(document, logArea));

        document.byId("mw-open-notepad").addEventHandler(MouseEvent.CLICK, e ->
                openNotepadWindow(document, logArea));

        document.byId("mw-open-color").addEventHandler(MouseEvent.CLICK, e ->
                openColorPickerWindow(document, logArea));

        document.byId("mw-open-google").addEventHandler(MouseEvent.CLICK, e ->
                openGoogleWindow(document, logArea));

        document.byId("mw-open-youtube").addEventHandler(MouseEvent.CLICK, e ->
                openYouTubeWindow(document, logArea));

        // Ad-blocker toggle button
        Element toggleBtn = document.byId("mw-toggle-adblock");
        toggleBtn.addEventHandler(MouseEvent.CLICK, e -> {
            adBlockEnabled = !adBlockEnabled;
            String label = adBlockEnabled ? "Ad-Blocker: ON" : "Ad-Blocker: OFF";
            toggleBtn.setInnerHtml(
                    "<i class=\"fa-solid fa-shield-halved mr-1\"></i> " + label);
            if (adBlockEnabled) {
                toggleBtn.addClass("jux-btn-accent");
            } else {
                toggleBtn.removeClass("jux-btn-accent");
            }
            appendLog(logArea, "Ad-blocker " + (adBlockEnabled ? "enabled" : "disabled")
                    + " for new windows");
        });

        // Listen to the global window list for changes
        Window.getWindows().addListener((ListChangeListener<Window>) change -> {
            Platform.runLater(() -> refreshWindowList(document));
        });

        // Initial refresh
        refreshWindowList(document);
        appendLog(logArea, "Multi-window demo ready. Open some windows!");
    }

    /**
     * Opens a System Info window showing real JVM, OS, and hardware details.
     */
    private void openSystemInfoWindow(Document document, Element logArea) {
        Thread.ofVirtual().name("mw-system-thread").start(() -> {
            windowCounter++;
            Window win = createSecondaryWindow(
                    "System Info #" + windowCounter, 420, 680);
            win.loadHtml(loadHtmlResource("/showcase-web/pages/mw-system-info.html"));

            // Serve actual system info via IPC when the JS side requests it
            win.command("get-system-info", msg ->
                    IpcResponse.Ok.raw(buildSystemInfoJson()));

            setupWindowEvents(win, "System Info", document, logArea);

            Platform.runLater(() -> {
                appendLog(logArea, "Opened: System Info #" + windowCounter);
                refreshWindowList(document);
            });

            win.show();
        });
    }

    /**
     * Opens a Quick Notepad window.
     */
    private void openNotepadWindow(Document document, Element logArea) {
        Thread.ofVirtual().name("mw-notepad-thread").start(() -> {
            windowCounter++;
            Window win = createSecondaryWindow(
                    "Notepad #" + windowCounter, 500, 400);
            win.loadHtml(loadHtmlResource("/showcase-web/pages/mw-notepad.html"));

            setupWindowEvents(win, "Notepad", document, logArea);

            Platform.runLater(() -> {
                appendLog(logArea, "Opened: Notepad #" + windowCounter);
                refreshWindowList(document);
            });

            win.show();
        });
    }

    /**
     * Opens a Color Picker window.
     */
    private void openColorPickerWindow(Document document, Element logArea) {
        Thread.ofVirtual().name("mw-color-thread").start(() -> {
            windowCounter++;
            Window win = createSecondaryWindow(
                    "Color Picker #" + windowCounter, 380, 580);
            win.loadHtml(loadHtmlResource("/showcase-web/pages/mw-color-picker.html"));

            setupWindowEvents(win, "Color Picker", document, logArea);

            Platform.runLater(() -> {
                appendLog(logArea, "Opened: Color Picker #" + windowCounter);
                refreshWindowList(document);
            });

            win.show();
        });
    }

    /**
     * Opens a window that loads Google via a remote URL with an ad-blocking
     * interceptor. Demonstrates {@code window.loadUrl()} with an external
     * HTTPS URL and {@code NetworkInterceptorChain} for request filtering.
     */
    private void openGoogleWindow(Document document, Element logArea) {
        Thread.ofVirtual().name("mw-google-thread").start(() -> {
            windowCounter++;
            Window win = createSecondaryWindow(
                    "Google #" + windowCounter, 1024, 720);

            // Install ad-blocking interceptor before loading
            installAdBlocker(win, logArea);

            win.loadUrl("https://www.google.com");

            setupWindowEvents(win, "Google", document, logArea);

            String adLabel = adBlockEnabled ? ", ad-blocker ON" : ", no ad-blocker";
            Platform.runLater(() -> {
                appendLog(logArea, "Opened: Google #" + windowCounter
                        + " (remote URL" + adLabel + ")");
                refreshWindowList(document);
            });

            win.show();
        });
    }

    /**
     * Opens a window that loads YouTube via a remote URL with the same
     * ad-blocking interceptor.
     */
    private void openYouTubeWindow(Document document, Element logArea) {
        Thread.ofVirtual().name("mw-youtube-thread").start(() -> {
            windowCounter++;
            Window win = createSecondaryWindow(
                    "YouTube #" + windowCounter, 1100, 750);

            installAdBlocker(win, logArea);

            win.loadUrl("https://www.youtube.com");

            setupWindowEvents(win, "YouTube", document, logArea);

            String ytAdLabel = adBlockEnabled ? ", ad-blocker ON" : ", no ad-blocker";
            Platform.runLater(() -> {
                appendLog(logArea, "Opened: YouTube #" + windowCounter
                        + " (remote URL" + ytAdLabel + ")");
                refreshWindowList(document);
            });

            win.show();
        });
    }

    /**
     * Installs an ad-blocking request interceptor on the given window.
     * Blocks requests to known ad/tracking domains and URL patterns.
     *
     * @param win     the window to protect
     * @param logArea the log element to report blocked requests
     */
    private void installAdBlocker(Window win, Element logArea) {
        if (!adBlockEnabled) {
            return;
        }
        String windowTitle = win.getTitle();
        win.getNetworkInterceptorChain().addRequestInterceptor("ad-blocker", request -> {
            String host = request.getUri().getHost();
            String url = request.getUri().toString();

            boolean blocked = host != null && isAdHost(host);

            if (blocked) {
                System.out.println("[" + windowTitle + "] BLOCK " + url);
                Platform.runLater(() ->
                        appendLog(logArea, "Blocked: " + truncate(url, 80)));
                return RequestDecision.block("Ad/tracking blocked");
            }

            System.out.println("[" + windowTitle + "]       " + url);
            return RequestDecision.proceed(request);
        });
    }

    /**
     * Lazily loaded blocked domains from {@code /block-list.txt}. Loaded on
     * first access via {@link #getBlockedDomains()}, not at class-load time.
     * Thread-safe via double-checked locking on the class monitor.
     */
    private static volatile Set<String> blockedDomains;

    /**
     * Returns the blocked domains set, loading it lazily on first call.
     * The set is immutable and thread-safe for concurrent lookups.
     *
     * @return the unmodifiable set of blocked domain names
     */
    private static Set<String> getBlockedDomains() {
        Set<String> result = blockedDomains;
        if (result == null) {
            synchronized (MultiWindowPage.class) {
                result = blockedDomains;
                if (result == null) {
                    result = loadBlockList();
                    blockedDomains = result;
                }
            }
        }
        return result;
    }

    /**
     * Loads the block list from the classpath resource {@code /block-list.txt}.
     * Lines starting with {@code #} are comments, blank lines are skipped.
     *
     * @return an unmodifiable set of blocked domain names
     */
    private static Set<String> loadBlockList() {
        Set<String> domains = new HashSet<>();
        try (InputStream in = MultiWindowPage.class.getResourceAsStream("/block-list.txt")) {
            if (in == null) {
                System.err.println("[Ad-Blocker] block-list.txt not found on classpath");
                return Set.of();
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.strip();
                    if (!line.isEmpty() && !line.startsWith("#")) {
                        domains.add(line.toLowerCase());
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("[Ad-Blocker] Failed to load block-list.txt: " + e.getMessage());
        }
        System.out.println("[Ad-Blocker] Loaded " + domains.size() + " blocked domains");
        return Collections.unmodifiableSet(domains);
    }

    /**
     * Checks whether a hostname matches any blocked domain. Walks up the
     * domain hierarchy so that blocking {@code doubleclick.net} also blocks
     * {@code ad.doubleclick.net} and {@code static.ads.doubleclick.net}.
     *
     * @param host the hostname to check (e.g. {@code ad.doubleclick.net})
     * @return {@code true} if the host or any parent domain is blocked
     */
    private static boolean isAdHost(String host) {
        if (host == null || host.isEmpty()) {
            return false;
        }
        host = host.toLowerCase();
        // Strip trailing dot (FQDN notation)
        if (host.endsWith(".")) {
            host = host.substring(0, host.length() - 1);
        }
        Set<String> blocked = getBlockedDomains();
        // Walk up: ad.doubleclick.net → doubleclick.net → net
        String domain = host;
        while (domain.contains(".")) {
            if (blocked.contains(domain)) {
                return true;
            }
            domain = domain.substring(domain.indexOf('.') + 1);
        }
        return blocked.contains(domain);
    }

    /**
     * Truncates a string to the given max length, appending "..." if truncated.
     */
    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }

    /**
     * Creates a secondary window with common settings.
     */
    private Window createSecondaryWindow(String title, int width, int height) {
        Window win = new Window();
        win.setOwner(primaryWindow);
        win.setTitle(title);
        win.setSize(width, height);
        win.initWebView(true);
        win.center();
        return win;
    }

    /**
     * Registers lifecycle event handlers on a secondary window.
     */
    private void setupWindowEvents(Window win, String label, Document document, Element logArea) {
        win.addEventHandler(WindowEvent.WINDOW_SHOWN, e ->
                Platform.runLater(() -> appendLog(logArea, label + " shown")));

        win.addEventHandler(WindowEvent.WINDOW_HIDDEN, e ->
                Platform.runLater(() -> {
                    appendLog(logArea, label + " closed");
                    refreshWindowList(document);
                }));

        win.addEventHandler(WindowEvent.FOCUSED, e ->
                Platform.runLater(() -> appendLog(logArea, label + " focused")));

        win.addEventHandler(WindowEvent.MAXIMIZED, e ->
                Platform.runLater(() -> appendLog(logArea, label + " maximized")));

        win.addEventHandler(WindowEvent.RESTORED, e ->
                Platform.runLater(() -> appendLog(logArea, label + " restored")));
    }

    /**
     * Rebuilds the active windows list in the UI.
     */
    private void refreshWindowList(Document document) {
        document().ifPresent(doc -> {
            Element list = doc.byId("mw-list");
            var windows = Window.getWindows();
            int count = windows.size();

            doc.byId("mw-count").setInnerText("(" + count + " open)");

            if (count <= 1) {
                list.setInnerHtml("<div class=\"text-gray-600 text-sm italic\">No secondary windows open</div>");
                return;
            }

            StringBuilder html = new StringBuilder();
            for (Window w : windows) {
                if (w == primaryWindow) continue;
                String title = w.getTitle() != null ? w.getTitle() : "Untitled";
                html.append("<div class=\"flex items-center justify-between bg-gray-900/50 border border-gray-800 rounded-lg px-3 py-2\">");
                html.append("<div class=\"flex items-center gap-2\">");
                html.append("<span class=\"w-2 h-2 rounded-full bg-emerald-400\"></span>");
                html.append("<span class=\"text-sm text-white\">").append(escapeHtml(title)).append("</span>");
                html.append("<span class=\"text-xs text-gray-600\">");
                html.append(Math.round(w.getWidth())).append("x").append(Math.round(w.getHeight()));
                html.append("</span>");
                html.append("</div>");
                html.append("<span class=\"text-xs text-gray-500\">").append(w.isFocused() ? "focused" : "").append("</span>");
                html.append("</div>");
            }
            list.setInnerHtml(html.toString());
        });
    }

    /**
     * Collects real system information and returns it as a JSON string.
     *
     * <p>Gathers JVM heap stats, physical memory (via OperatingSystemMXBean),
     * disk usage, hostname, PID, JVM uptime, and OS/architecture details.</p>
     */
    private static String buildSystemInfoJson() {
        Runtime rt = Runtime.getRuntime();

        // JVM heap
        long heapUsed = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
        long heapTotal = rt.totalMemory() / (1024 * 1024);
        int heapPct = heapTotal > 0 ? (int) (heapUsed * 100 / heapTotal) : 0;

        // Physical memory via OperatingSystemMXBean
        long physTotal = 0;
        long physFree = 0;
        var osBean = ManagementFactory.getOperatingSystemMXBean();
        if (osBean instanceof com.sun.management.OperatingSystemMXBean sunBean) {
            physTotal = sunBean.getTotalMemorySize() / (1024 * 1024);
            physFree = sunBean.getFreeMemorySize() / (1024 * 1024);
        }
        long physUsed = physTotal - physFree;
        int physPct = physTotal > 0 ? (int) (physUsed * 100 / physTotal) : 0;

        // Disk (system root)
        File root = File.listRoots().length > 0 ? File.listRoots()[0] : new File("/");
        long diskTotalGb = root.getTotalSpace() / (1024 * 1024 * 1024);
        long diskFreeGb = root.getUsableSpace() / (1024 * 1024 * 1024);
        long diskUsedGb = diskTotalGb - diskFreeGb;
        int diskPct = diskTotalGb > 0 ? (int) (diskUsedGb * 100 / diskTotalGb) : 0;

        // Hostname
        String hostname;
        try {
            hostname = InetAddress.getLocalHost().getHostName();
        } catch (Exception _) {
            hostname = System.getenv("COMPUTERNAME");
            if (hostname == null) hostname = System.getenv("HOSTNAME");
            if (hostname == null) hostname = "unknown";
        }

        // PID
        long pid = ProcessHandle.current().pid();

        // JVM uptime
        long uptimeMs = ManagementFactory.getRuntimeMXBean().getUptime();
        long uptimeSec = uptimeMs / 1000;
        String jvmUptime = (uptimeSec / 3600) + "h " + ((uptimeSec % 3600) / 60) + "m " + (uptimeSec % 60) + "s";

        return "{" +
                "\"javaVersion\":\"" + jsonEscape(System.getProperty("java.version")) + "\"," +
                "\"jvmVendor\":\"" + jsonEscape(System.getProperty("java.vm.vendor", "unknown")) + "\"," +
                "\"osName\":\"" + jsonEscape(System.getProperty("os.name")) + "\"," +
                "\"osVersion\":\"" + jsonEscape(System.getProperty("os.version")) + "\"," +
                "\"arch\":\"" + jsonEscape(System.getProperty("os.arch")) + "\"," +
                "\"cpus\":" + rt.availableProcessors() + "," +
                "\"hostname\":\"" + jsonEscape(hostname) + "\"," +
                "\"heapUsedMb\":" + heapUsed + "," +
                "\"heapTotalMb\":" + heapTotal + "," +
                "\"heapPct\":" + heapPct + "," +
                "\"physUsedMb\":" + physUsed + "," +
                "\"physTotalMb\":" + physTotal + "," +
                "\"physPct\":" + physPct + "," +
                "\"pid\":" + pid + "," +
                "\"jvmUptime\":\"" + jvmUptime + "\"," +
                "\"diskUsed\":\"" + diskUsedGb + " GB\"," +
                "\"diskTotal\":\"" + diskTotalGb + " GB\"," +
                "\"diskFree\":\"" + diskFreeGb + " GB\"," +
                "\"diskPct\":" + diskPct + "," +
                "\"userDir\":\"" + jsonEscape(System.getProperty("user.dir")) + "\"" +
                "}";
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
     * Loads an HTML resource file as a string.
     */
    private static String loadHtmlResource(String path) {
        try (InputStream in = MultiWindowPage.class.getResourceAsStream(path)) {
            if (in == null) {
                return "<html><body style='background:#0f172a;color:#e2e8f0;padding:24px;font-family:sans-serif'>"
                        + "<h1>Resource not found</h1><p>" + path + "</p></body></html>";
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "<html><body style='background:#0f172a;color:#e2e8f0;padding:24px'>"
                    + "<h1>Error</h1><p>" + e.getMessage() + "</p></body></html>";
        }
    }

    /** Escapes HTML special characters. */
    private static String escapeHtml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** Escapes special characters for JSON string values. */
    private static String jsonEscape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }
}
