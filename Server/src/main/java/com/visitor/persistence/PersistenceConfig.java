package com.visitor.persistence;

import java.net.URI;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/**
 * Immutable persistence configuration resolved from environment variables with Java system-property
 * fallbacks ({@code -Domen.db.*} / {@code -Domen.dynamodb.*}).
 *
 * <p>Defaults to {@code OMEN_DB_BACKEND=memory} so offline development and {@code mvn -B -o test}
 * require zero AWS credentials or network access.
 */
public final class PersistenceConfig {
    public static final String BACKEND_MEMORY = "memory";
    public static final String BACKEND_DYNAMODB = "dynamodb";

    public static final String DEFAULT_REGION = "us-east-1";
    public static final String DEFAULT_TABLE_PREFIX = "omen_";
    public static final int DEFAULT_MATCH_QUEUE_CAPACITY = 256;
    public static final int DEFAULT_REPLAY_TTL_DAYS = 30;
    public static final int DEFAULT_SUMMARY_TTL_DAYS = 180;
    public static final long DEFAULT_HEALTH_CACHE_MS = 30_000L;

    public final String backend;
    public final URI endpointOverride;
    public final String region;
    public final String tablePrefix;
    public final int matchQueueCapacity;
    public final int replayTtlDays;
    public final int summaryTtlDays;
    public final long healthCacheMs;

    public PersistenceConfig(String backend,
                             URI endpointOverride,
                             String region,
                             String tablePrefix,
                             int matchQueueCapacity,
                             int replayTtlDays,
                             int summaryTtlDays,
                             long healthCacheMs) {
        String normalizedBackend = backend == null || backend.trim().isEmpty()
                ? BACKEND_MEMORY
                : backend.trim().toLowerCase(Locale.ROOT);
        if (!BACKEND_MEMORY.equals(normalizedBackend) && !BACKEND_DYNAMODB.equals(normalizedBackend)) {
            throw new IllegalArgumentException("Unsupported OMEN_DB_BACKEND: " + backend);
        }
        this.backend = normalizedBackend;
        this.endpointOverride = endpointOverride;
        this.region = region == null || region.trim().isEmpty() ? DEFAULT_REGION : region.trim();
        this.tablePrefix = tablePrefix == null ? DEFAULT_TABLE_PREFIX : tablePrefix.trim();
        this.matchQueueCapacity = Math.max(1, matchQueueCapacity);
        this.replayTtlDays = Math.max(1, replayTtlDays);
        this.summaryTtlDays = Math.max(1, summaryTtlDays);
        this.healthCacheMs = Math.max(0L, healthCacheMs);
    }

    public static PersistenceConfig fromEnvironment() {
        return fromSources(System.getenv(), System.getProperties());
    }

    public static PersistenceConfig fromSources(Map<String, String> env, Properties props) {
        String backend = resolve(env, props, "OMEN_DB_BACKEND", "omen.db.backend", BACKEND_MEMORY);
        String endpointStr = resolve(env, props, "OMEN_DYNAMODB_ENDPOINT", "omen.dynamodb.endpoint", "");
        URI endpoint = endpointStr.isEmpty() ? null : URI.create(endpointStr);
        String region = resolve(env, props, "OMEN_DYNAMODB_REGION", "omen.dynamodb.region", "");
        if (region.isEmpty()) {
            region = resolve(env, props, "AWS_REGION", "aws.region", DEFAULT_REGION);
        }
        String prefix = resolve(env, props, "OMEN_DYNAMODB_TABLE_PREFIX", "omen.dynamodb.tablePrefix", DEFAULT_TABLE_PREFIX);
        int queueCap = parseInt(resolve(env, props, "OMEN_DB_MATCH_QUEUE_CAPACITY", "omen.db.matchQueueCapacity", ""),
                DEFAULT_MATCH_QUEUE_CAPACITY);
        int replayDays = parseInt(resolve(env, props, "OMEN_DB_REPLAY_TTL_DAYS", "omen.db.replayTtlDays", ""),
                DEFAULT_REPLAY_TTL_DAYS);
        int summaryDays = parseInt(resolve(env, props, "OMEN_DB_SUMMARY_TTL_DAYS", "omen.db.summaryTtlDays", ""),
                DEFAULT_SUMMARY_TTL_DAYS);
        long healthCache = parseLong(resolve(env, props, "OMEN_DB_HEALTH_CACHE_MS", "omen.db.healthCacheMs", ""),
                DEFAULT_HEALTH_CACHE_MS);
        return new PersistenceConfig(backend, endpoint, region, prefix, queueCap, replayDays, summaryDays, healthCache);
    }

    public static PersistenceConfig inMemoryDefaults() {
        return new PersistenceConfig(BACKEND_MEMORY, null, DEFAULT_REGION, DEFAULT_TABLE_PREFIX,
                DEFAULT_MATCH_QUEUE_CAPACITY, DEFAULT_REPLAY_TTL_DAYS, DEFAULT_SUMMARY_TTL_DAYS, DEFAULT_HEALTH_CACHE_MS);
    }

    public static PersistenceConfig dynamoDb(String tablePrefix, URI endpointOverride) {
        return new PersistenceConfig(BACKEND_DYNAMODB, endpointOverride, DEFAULT_REGION, tablePrefix,
                DEFAULT_MATCH_QUEUE_CAPACITY, DEFAULT_REPLAY_TTL_DAYS, DEFAULT_SUMMARY_TTL_DAYS, DEFAULT_HEALTH_CACHE_MS);
    }

    public boolean isDynamoDb() {
        return BACKEND_DYNAMODB.equals(backend);
    }

    public String profilesTable() {
        return tablePrefix + "profiles";
    }

    public String decksTable() {
        return tablePrefix + "decks";
    }

    public String matchesTable() {
        return tablePrefix + "matches";
    }

    public String sessionsTable() {
        return tablePrefix + "sessions";
    }

    public String runsTable() {
        return tablePrefix + "runs";
    }

    /** True only when an explicit endpoint override targets loopback (for local DynamoDB testing). */
    public boolean isLoopbackEndpoint() {
        if (endpointOverride == null || endpointOverride.getHost() == null) {
            return false;
        }
        String host = endpointOverride.getHost().toLowerCase(Locale.ROOT);
        return "localhost".equals(host) || "127.0.0.1".equals(host) || "::1".equals(host) || "[::1]".equals(host);
    }

    public long computeReplayExpiryEpochSec(long nowEpochMs) {
        return (nowEpochMs / 1000L) + (replayTtlDays * 86_400L);
    }

    public long computeSummaryExpiryEpochSec(long nowEpochMs) {
        return (nowEpochMs / 1000L) + (summaryTtlDays * 86_400L);
    }

    private static String resolve(Map<String, String> env, Properties props,
                                  String envKey, String propKey, String defaultValue) {
        String val = props == null ? null : props.getProperty(propKey);
        if (val != null && !val.trim().isEmpty()) {
            return val.trim();
        }
        val = env == null ? null : env.get(envKey);
        if (val != null && !val.trim().isEmpty()) {
            return val.trim();
        }
        return defaultValue;
    }

    private static int parseInt(String raw, int fallback) {
        if (raw == null || raw.isEmpty()) return fallback;
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static long parseLong(String raw, long fallback) {
        if (raw == null || raw.isEmpty()) return fallback;
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
