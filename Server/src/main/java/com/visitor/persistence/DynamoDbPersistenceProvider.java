package com.visitor.persistence;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClientBuilder;
import software.amazon.awssdk.services.dynamodb.model.DescribeTableRequest;
import software.amazon.awssdk.services.dynamodb.model.DescribeTableResponse;
import software.amazon.awssdk.services.dynamodb.model.TableStatus;

import java.util.Objects;
import java.util.function.LongSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * AWS SDK v2 {@link PersistenceProvider} backed by 4 separate On-Demand DynamoDB tables
 * ({@code <prefix>profiles}, {@code <prefix>decks}, {@code <prefix>matches}, {@code <prefix>sessions})
 * with TTL-cached {@code /health} readiness checks and zero hardcoded AWS credentials.
 */
public final class DynamoDbPersistenceProvider implements PersistenceProvider {
    private static final Logger LOG = Logger.getLogger(DynamoDbPersistenceProvider.class.getName());

    private final PersistenceConfig config;
    private final DynamoDbClient client;
    private final boolean ownsClient;
    private final LongSupplier clockMillis;
    private final DynamoDbProfileRepository profileRepository;
    private final DynamoDbDeckRepository deckRepository;
    private final DynamoDbReplayBlobStore replayBlobStore;
    private final DynamoDbMatchLogRepository matchLogRepository;
    private final DynamoDbSessionRepository sessionRepository;
    private final DynamoDbTournamentRunRepository tournamentRunRepository;

    private final Object healthLock = new Object();
    private volatile long lastHealthCheckEpochMs = Long.MIN_VALUE;
    private volatile boolean lastHealthResult = false;

    public DynamoDbPersistenceProvider(PersistenceConfig config,
                                       DynamoDbClient client,
                                       boolean ownsClient,
                                       LongSupplier clockMillis) {
        this.config = Objects.requireNonNull(config, "config");
        this.client = Objects.requireNonNull(client, "client");
        this.ownsClient = ownsClient;
        this.clockMillis = clockMillis == null ? System::currentTimeMillis : clockMillis;
        this.profileRepository = new DynamoDbProfileRepository(client, config.profilesTable());
        this.deckRepository = new DynamoDbDeckRepository(client, config.decksTable());
        this.replayBlobStore = new DynamoDbReplayBlobStore(client, config.matchesTable(), this.clockMillis);
        this.matchLogRepository = new DynamoDbMatchLogRepository(
                client, config.matchesTable(), this.replayBlobStore, this.clockMillis);
        this.sessionRepository = new DynamoDbSessionRepository(client, config.sessionsTable(), this.clockMillis);
        this.tournamentRunRepository = new DynamoDbTournamentRunRepository(client, config.runsTable());
    }

    public static DynamoDbPersistenceProvider create(PersistenceConfig config) {
        Objects.requireNonNull(config, "config");
        DynamoDbClientBuilder builder = DynamoDbClient.builder()
                .region(Region.of(config.region))
                .httpClientBuilder(UrlConnectionHttpClient.builder());
        if (config.endpointOverride != null) {
            builder.endpointOverride(config.endpointOverride);
            if (config.isLoopbackEndpoint()) {
                // Static local-only placeholder credentials permitted exclusively for loopback DynamoDB Local.
                builder.credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create("local", "local")));
            } else {
                builder.credentialsProvider(DefaultCredentialsProvider.create());
            }
        } else {
            builder.credentialsProvider(DefaultCredentialsProvider.create());
        }
        return new DynamoDbPersistenceProvider(config, builder.build(), true, System::currentTimeMillis);
    }

    @Override
    public String backendName() {
        return PersistenceConfig.BACKEND_DYNAMODB;
    }

    @Override
    public ProfileRepository profiles() {
        return profileRepository;
    }

    @Override
    public DeckRepository decks() {
        return deckRepository;
    }

    @Override
    public MatchLogRepository matchLogs() {
        return matchLogRepository;
    }

    @Override
    public SessionRepository sessions() {
        return sessionRepository;
    }

    @Override
    public TournamentRunRepository runs() {
        return tournamentRunRepository;
    }

    @Override
    public ReplayBlobStore replayBlobStore() {
        return replayBlobStore;
    }

    /**
     * TTL-cached lightweight readiness probe using {@code DescribeTable} on the profiles table.
     * Avoids per-probe DynamoDB RPCs on {@code GET /health} and never leaks ARNs or endpoints.
     */
    @Override
    public boolean isHealthy() {
        long now = clockMillis.getAsLong();
        long last = lastHealthCheckEpochMs;
        if (last != Long.MIN_VALUE && (now - last) < config.healthCacheMs) {
            return lastHealthResult;
        }
        synchronized (healthLock) {
            now = clockMillis.getAsLong();
            if (lastHealthCheckEpochMs != Long.MIN_VALUE && (now - lastHealthCheckEpochMs) < config.healthCacheMs) {
                return lastHealthResult;
            }
            boolean ok = probeDynamoDb();
            lastHealthResult = ok;
            lastHealthCheckEpochMs = now;
            return ok;
        }
    }

    private boolean probeDynamoDb() {
        try {
            DescribeTableResponse resp = client.describeTable(DescribeTableRequest.builder()
                    .tableName(config.profilesTable())
                    .build());
            if (resp == null || resp.table() == null) {
                return false;
            }
            TableStatus status = resp.table().tableStatus();
            return status == TableStatus.ACTIVE || status == TableStatus.UPDATING;
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "DynamoDB readiness probe failed");
            return false;
        }
    }

    @Override
    public void close() {
        if (ownsClient) {
            try {
                client.close();
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Error closing DynamoDbClient", e);
            }
        }
    }
}
