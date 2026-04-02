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

package xss.it.jux.net;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Factory for creating structured network event loggers. Produces
 * {@code Consumer<NetworkEvent>} instances that plug directly into
 * {@link NetworkInterceptorChain#addNetworkEventListener(Consumer)}.
 *
 * <p>Example — log to console:</p>
 * <pre>{@code
 * chain.addNetworkEventListener(NetworkLogger.toConsole());
 * }</pre>
 *
 * <p>Example — log to java.util.logging:</p>
 * <pre>{@code
 * chain.addNetworkEventListener(
 *     NetworkLogger.toLogger(Logger.getLogger("network"))
 * );
 * }</pre>
 *
 * <p>Example — custom output:</p>
 * <pre>{@code
 * List<String> logLines = new ArrayList<>();
 * chain.addNetworkEventListener(NetworkLogger.to(logLines::add));
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/26/2026
 * Project: jux-toolkit
 */
public final class NetworkLogger {

    /** Timestamp formatter for log lines. */
    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("HH:mm:ss.SSS").withZone(ZoneId.systemDefault());

    /**
     * Not meant to be instantiated.
     */
    private NetworkLogger() {}

    /**
     * Returns a network event listener that logs to {@code System.out}.
     *
     * @return a consumer that prints formatted log lines to stdout
     */
    public static Consumer<NetworkEvent> toConsole() {
        return to(System.out::println);
    }

    /**
     * Returns a network event listener that logs to a {@link Logger}
     * at {@link Level#INFO} level.
     *
     * @param logger the logger to write to
     * @return a consumer that logs formatted messages
     */
    public static Consumer<NetworkEvent> toLogger(Logger logger) {
        Objects.requireNonNull(logger, "logger");
        return to(line -> logger.log(Level.INFO, line));
    }

    /**
     * Returns a network event listener that sends formatted log lines
     * to the given consumer. Use this for custom log destinations
     * (files, lists, network sinks, etc.).
     *
     * @param output the consumer that receives each formatted log line
     * @return a consumer that formats and forwards network events
     */
    public static Consumer<NetworkEvent> to(Consumer<String> output) {
        Objects.requireNonNull(output, "output");
        return event -> output.accept(format(event));
    }

    /**
     * Formats a network event into a human-readable log line.
     *
     * @param event the network event to format
     * @return a formatted string
     */
    private static String format(NetworkEvent event) {
        long ts = switch (event) {
            case NetworkEvent.RequestStarted e -> e.timestampMs();
            case NetworkEvent.ResponseReceived e -> e.timestampMs();
            case NetworkEvent.RequestBlocked e -> e.timestampMs();
            case NetworkEvent.RequestRedirected e -> e.timestampMs();
            case NetworkEvent.ResponseMocked e -> e.timestampMs();
            case NetworkEvent.RequestFailed e -> e.timestampMs();
        };
        String time = TIME_FMT.format(Instant.ofEpochMilli(ts));

        return switch (event) {
            case NetworkEvent.RequestStarted e ->
                    "[%s] → %s %s".formatted(time, e.request().getMethod(), e.request().getUri());

            case NetworkEvent.ResponseReceived e ->
                    "[%s] ← %d %s (%dms)".formatted(
                            time, e.response().getStatusCode(),
                            e.response().getRequest().getUri(),
                            e.response().getResponseTimeMs());

            case NetworkEvent.RequestBlocked e ->
                    "[%s] ✕ BLOCKED %s — %s".formatted(time, e.request().getUri(), e.reason());

            case NetworkEvent.RequestRedirected e ->
                    "[%s] ↪ REDIRECT %s → %s".formatted(time, e.original().getUri(), e.newUri());

            case NetworkEvent.ResponseMocked e ->
                    "[%s] ⚡ MOCK %d %s".formatted(time, e.statusCode(), e.request().getUri());

            case NetworkEvent.RequestFailed e ->
                    "[%s] ✕ FAILED %s — %s".formatted(time, e.request().getUri(), e.error());
        };
    }
}
