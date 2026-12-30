package com.thinklab.infrastructure.adapter.out.persistence.repository;

import com.mongodb.client.model.IndexModel;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.thinklab.kit.data.DeclaredIndexes;
import jakarta.inject.Singleton;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * The indexes of the collection, which the kit creates at startup (kit ADR-012). An event of the provider is handled once, and forgotten
 * after thirty days.
 */
@Singleton
public class ProcessedEventIndexes implements DeclaredIndexes {

    @Override
    public String collection() {
        return ProcessedEventMongoRepositoryAdapter.COLLECTION_NAME;
    }

    @Override
    public List<IndexModel> indexes() {
        return List.of(
                new IndexModel(Indexes.ascending("connectionId", "eventId"), new IndexOptions().name("connectionId_1_eventId_1").unique(true)),
                new IndexModel(Indexes.ascending("processedAt"), new IndexOptions().name("processedAt_ttl").expireAfter(30L, TimeUnit.DAYS)));
    }
}
