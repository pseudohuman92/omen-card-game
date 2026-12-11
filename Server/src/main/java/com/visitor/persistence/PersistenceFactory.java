package com.visitor.persistence;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import java.util.function.LongSupplier;
import java.util.logging.Logger;

/**
 * Factory creating the active {@link PersistenceProvider} from environment/system configuration.
 */
public final class PersistenceFactory {
    private static final Logger LOG = Logger.getLogger(PersistenceFactory.class.getName());

    private PersistenceFactory() {
    }

    public static PersistenceProvider createFromEnvironment() {
        return create(PersistenceConfig.fromEnvironment());
    }

    public static PersistenceProvider create(PersistenceConfig config) {
        PersistenceConfig effective = config == null ? PersistenceConfig.inMemoryDefaults() : config;
        if (!effective.isDynamoDb()) {
            LOG.info("Initializing OMEN persistence backend=memory");
            return new InMemoryPersistenceProvider();
        }
        LOG.info(() -> "Initializing OMEN persistence backend=dynamodb region=" + effective.region
                + " tablePrefix=" + effective.tablePrefix
                + " customEndpoint=" + (effective.endpointOverride != null));
        return DynamoDbPersistenceProvider.create(effective);
    }

    /** Test/DI seam allowing deterministic offline DynamoDB tests with an injected {@link DynamoDbClient}. */
    public static PersistenceProvider createDynamoDb(PersistenceConfig config,
                                                     DynamoDbClient client,
                                                     LongSupplier clockMillis) {
        return new DynamoDbPersistenceProvider(config, client, false, clockMillis);
    }
}
