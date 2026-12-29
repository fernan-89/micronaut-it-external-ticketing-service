package com.thinklab.infrastructure.adapter.out.persistence.repository;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;
import com.mongodb.reactivestreams.client.MongoCollection;
import com.thinklab.domain.exception.DuplicateConnectionException;
import com.thinklab.domain.exception.InvalidConnectionStatusException;
import com.thinklab.domain.model.Connection;
import com.thinklab.domain.model.Connection.ConnectionAuditEntry;
import com.thinklab.domain.model.Connection.ConnectionStatus;
import com.thinklab.domain.repository.ConnectionRepository;
import com.thinklab.infrastructure.adapter.out.persistence.entity.ConnectionDocument;
import com.thinklab.infrastructure.adapter.out.persistence.entity.ConnectionDocument.AuditEntryDocument;
import com.thinklab.infrastructure.adapter.out.persistence.entity.ConnectionDocument.ConnectionPersistenceMapper;
import com.thinklab.kit.data.MongoFailures;
import com.thinklab.kit.data.ServiceDatabase;
import jakarta.inject.Singleton;
import org.bson.conversions.Bson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * MongoDB Reactive Repository Adapter for the Connection aggregate, raw reactive-streams driver. Every change is a single atomic
 * {@code $set}/{@code $push} that also appends the audit entry, guarded by the status the connection was loaded with (ADR-033); every
 * lookup carries the organisation, except {@link #findByIdAnyTenant}, which the webhook needs.
 */
@Singleton
public class ConnectionMongoRepositoryAdapter implements ConnectionRepository {

    private static final Logger log = LoggerFactory.getLogger(ConnectionMongoRepositoryAdapter.class);
    static final String COLLECTION_NAME = "connections";
    private static final String FIELD_ID = "_id";
    private static final String FIELD_ORGANISATION = "organisationId";
    private static final String FIELD_STATUS = "status";

    private final ServiceDatabase database;

    public ConnectionMongoRepositoryAdapter(ServiceDatabase database) {
        this.database = database;
    }

    private MongoCollection<ConnectionDocument> getCollection() {
        return database.collection(COLLECTION_NAME, ConnectionDocument.class);
    }

    @Override
    public Mono<Connection> create(Connection connection) {
        log.debug("[PERSISTENCE] Monolithic create for Connection Aggregate: {}", connection.getId());

        return Mono.from(getCollection().insertOne(ConnectionPersistenceMapper.toDocument(connection)))
                .map(result -> connection)
                .onErrorMap(MongoFailures::isDuplicateKey, error -> new DuplicateConnectionException("A connection named '" + connection.getName() + "' already exists in this organisation."));
    }

    @Override
    public Mono<Connection> findById(UUID id, UUID organisationId) {
        return Mono.from(getCollection().find(Filters.and(Filters.eq(FIELD_ID, id), Filters.eq(FIELD_ORGANISATION, organisationId))).first())
                .map(ConnectionPersistenceMapper::toDomain);
    }

    @Override
    public Mono<Connection> findByIdAnyTenant(UUID id) {
        return Mono.from(getCollection().find(Filters.eq(FIELD_ID, id)).first()).map(ConnectionPersistenceMapper::toDomain);
    }

    @Override
    public Mono<Boolean> existsByName(String name, UUID organisationId) {
        return Mono.from(getCollection().countDocuments(Filters.and(Filters.eq(FIELD_ORGANISATION, organisationId), Filters.eq("name", name))))
                .map(count -> count > 0);
    }

    @Override
    public Flux<Connection> findAll(UUID organisationId) {
        return Flux.from(getCollection().find(Filters.eq(FIELD_ORGANISATION, organisationId))).map(ConnectionPersistenceMapper::toDomain);
    }

    @Override
    public Mono<Void> save(Connection connection, ConnectionStatus expectedStatus, ConnectionAuditEntry auditEntry) {
        Bson guard = Filters.and(Filters.eq(FIELD_ID, connection.getId()), Filters.eq(FIELD_ORGANISATION, connection.getOrganisationId()),
                Filters.eq(FIELD_STATUS, expectedStatus.name()));
        ConnectionDocument state = ConnectionPersistenceMapper.toDocument(connection);
        Bson update = Updates.combine(
                Updates.set("name", state.getName()),
                Updates.set("baseUrl", state.getBaseUrl()),
                Updates.set("secretRef", state.getSecretRef()),
                Updates.set("webhookSecretRef", state.getWebhookSecretRef()),
                Updates.set("integrationActor", state.getIntegrationActor()),
                Updates.set("projectKey", state.getProjectKey()),
                Updates.set("outboundStatus", state.getOutboundStatus()),
                Updates.set("inboundActions", state.getInboundActions()),
                Updates.set(FIELD_STATUS, state.getStatus()),
                Updates.set("updatedAt", Instant.now()),
                Updates.push("auditTrail", AuditEntryDocument.fromDomain(auditEntry))
        );
        return Mono.from(getCollection().updateOne(guard, update))
                .flatMap(result -> result.getMatchedCount() == 0
                        ? Mono.error(new InvalidConnectionStatusException("Connection was changed by someone else while this change was being recorded; read it again and retry."))
                        : Mono.<Void>empty())
                .onErrorMap(MongoFailures::isDuplicateKey, error -> new DuplicateConnectionException("A connection named '" + connection.getName() + "' already exists in this organisation."));
    }
}
