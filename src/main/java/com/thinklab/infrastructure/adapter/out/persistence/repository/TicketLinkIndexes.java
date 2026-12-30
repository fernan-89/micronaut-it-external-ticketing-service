package com.thinklab.infrastructure.adapter.out.persistence.repository;

import com.mongodb.client.model.IndexModel;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.thinklab.kit.data.DeclaredIndexes;
import jakarta.inject.Singleton;
import org.bson.Document;

import java.util.List;

/**
 * The indexes of the collection, which the kit creates at startup (kit ADR-012). An item is linked once to a connection, and a ticket to
 * one item; a link that has no ticket yet does not count for the second one.
 */
@Singleton
public class TicketLinkIndexes implements DeclaredIndexes {

    @Override
    public String collection() {
        return TicketLinkMongoRepositoryAdapter.COLLECTION_NAME;
    }

    @Override
    public List<IndexModel> indexes() {
        return List.of(
                new IndexModel(Indexes.ascending("organisationId", "connectionId", "subjectType", "subjectId"),
                        new IndexOptions().name("organisationId_1_connectionId_1_subjectType_1_subjectId_1").unique(true)),
                new IndexModel(Indexes.ascending("organisationId", "connectionId", "externalId"),
                        new IndexOptions().name("organisationId_1_connectionId_1_externalId_1")
                                .unique(true).partialFilterExpression(new Document("externalId", new Document("$type", "string")))),
                new IndexModel(Indexes.ascending("organisationId", "status"), new IndexOptions().name("organisationId_1_status_1")),
                TicketLinkMongoRepositoryAdapter.NEWEST_FIRST.index("organisationId"));
    }
}
