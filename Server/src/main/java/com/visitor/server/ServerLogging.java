package com.visitor.server;

import org.apache.commons.lang3.exception.ExceptionUtils;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.ConsoleHandler;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * Configures structured {@link java.util.logging} formatting and default levels for the OMEN
 * server. Respects an explicit {@code java.util.logging.config.file} when provided by operators.
 */
public final class ServerLogging {
    public static final String ROOT_PACKAGE = "com.visitor";
    public static final String LOG_LEVEL_PROPERTY = "visitor.log.level";

    private static final DateTimeFormatter ISO_UTC =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSX").withZone(ZoneOffset.UTC);
    private static final AtomicBoolean CONFIGURED = new AtomicBoolean(false);

    private ServerLogging() {
    }

    /** Idempotently installs the single-line structured formatter and server log level. */
    public static void configure() {
        if (!CONFIGURED.compareAndSet(false, true)) {
            return;
        }
        Level level = resolveLevel(System.getProperty(LOG_LEVEL_PROPERTY), Level.INFO);
        Logger packageLogger = Logger.getLogger(ROOT_PACKAGE);
        packageLogger.setLevel(level);

        if (System.getProperty("java.util.logging.config.file") != null) {
            return;
        }

        StructuredFormatter formatter = new StructuredFormatter();
        Logger rootLogger = Logger.getLogger("");
        boolean updatedConsoleHandler = false;
        for (Handler handler : rootLogger.getHandlers()) {
            if (handler instanceof ConsoleHandler) {
                handler.setFormatter(formatter);
                if (handler.getLevel().intValue() > level.intValue()) {
                    handler.setLevel(level);
                }
                updatedConsoleHandler = true;
            }
        }
        if (!updatedConsoleHandler) {
            ConsoleHandler handler = new ConsoleHandler();
            handler.setFormatter(formatter);
            handler.setLevel(level);
            rootLogger.addHandler(handler);
        }
    }

    static Level resolveLevel(String rawLevel, Level fallback) {
        if (rawLevel == null || rawLevel.trim().isEmpty()) {
            return fallback;
        }
        try {
            return Level.parse(rawLevel.trim().toUpperCase());
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }

    /** Single-line UTC structured log formatter with optional stack trace output. */
    public static final class StructuredFormatter extends Formatter {
        @Override
        public String format(LogRecord record) {
            StringBuilder sb = new StringBuilder(160);
            sb.append(ISO_UTC.format(Instant.ofEpochMilli(record.getMillis())))
                    .append(' ')
                    .append(record.getLevel().getName())
                    .append(" [")
                    .append(shortLoggerName(record.getLoggerName()))
                    .append("] [")
                    .append(Thread.currentThread().getName())
                    .append("] ")
                    .append(formatMessage(record))
                    .append(System.lineSeparator());
            Throwable thrown = record.getThrown();
            if (thrown != null) {
                sb.append(ExceptionUtils.getStackTrace(thrown));
            }
            return sb.toString();
        }

        private static String shortLoggerName(String loggerName) {
            if (loggerName == null || loggerName.isEmpty()) {
                return "root";
            }
            int lastDot = loggerName.lastIndexOf('.');
            return lastDot >= 0 && lastDot + 1 < loggerName.length()
                    ? loggerName.substring(lastDot + 1)
                    : loggerName;
        }
    }
}
