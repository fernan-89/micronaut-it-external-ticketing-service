package com.thinklab.infrastructure.adapter.out.persistence.repository;

import com.mongodb.reactivestreams.client.MongoCollection;
import com.thinklab.domain.repository.ProcessedEventRepository;
import com.thinklab.kit.data.MongoFailures;
import com.thinklab.kit.data.ServiceDatabase;
import jakarta.inject.Singleton;
import org.bson.Document;
import reactor.core.publisher.Mono;

import java.util.Date;
import java.util.UUID;

/**
 * Makes the webhook idempotent with an insert against a unique index on {@code (connectionId, eventId)}: the insert that succeeds is the
 * first delivery, a duplicate-key failure is a repeat. Entries carry {@code processedAt}, which a TTL index expires.
 */
@Singleton
public class ProcessedEventMongoRepositoryAdapter implements ProcessedEventRepository {

    static final String COLLECTION_NAME = "processed_events";

    private final ServiceDatabase database;

    public ProcessedEventMongoRepositoryAdapter(ServiceDatabase database) {
        this.database = database;
    }

    private MongoCollection<Document> getCollection() {
        return database.collection(COLLECTION_NAME);
    }

    @Override
    public Mono<Boolean> markProcessed(UUID connectionId, String eventId) {
        Document entry = new Document("connectionId", connectionId).append("eventId", eventId).append("processedAt", new Date());
        return Mono.from(getCollection().insertOne(entry))
                .thenReturn(true)
                .onErrorResume(MongoFailures::isDuplicateKey, error -> Mono.just(false));
    }
}
