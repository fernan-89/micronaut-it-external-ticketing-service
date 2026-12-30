package com.thinklab.infrastructure.adapter.out.persistence.repository;

import com.mongodb.client.model.IndexModel;
import com.thinklab.kit.data.DeclaredIndexes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Which indexes the service asks the kit for. That MongoDB creates and obeys them is proved in the integration suite. */
class DeclaredIndexesTest {

    private static List<String> names(DeclaredIndexes declared, Predicate<IndexModel> which) {
        return declared.indexes().stream().filter(which).map(index -> index.getOptions().getName()).toList();
    }

    @Test
    @DisplayName("connection: every index keeps the name it has in the databases that already exist")
    void connectionIndexes() {
        ConnectionIndexes declared = new ConnectionIndexes();

        assertEquals(ConnectionMongoRepositoryAdapter.COLLECTION_NAME, declared.collection());
        assertEquals(List.of("organisationId_1_name_1"), names(declared, index -> true));
        assertEquals(List.of("organisationId_1_name_1"), names(declared, index -> index.getOptions().isUnique()));
    }

    @Test
    @DisplayName("ticket link: every index keeps the name it has in the databases that already exist")
    void ticketLinkIndexes() {
        TicketLinkIndexes declared = new TicketLinkIndexes();

        assertEquals(TicketLinkMongoRepositoryAdapter.COLLECTION_NAME, declared.collection());
        assertEquals(List.of("organisationId_1_connectionId_1_subjectType_1_subjectId_1", "organisationId_1_connectionId_1_externalId_1", "organisationId_1_status_1", "organisationId_1_createdAt_-1__id_-1"), names(declared, index -> true));
        assertEquals(List.of("organisationId_1_connectionId_1_subjectType_1_subjectId_1", "organisationId_1_connectionId_1_externalId_1"), names(declared, index -> index.getOptions().isUnique()));
        assertEquals(List.of("organisationId_1_connectionId_1_externalId_1"), names(declared, index -> index.getOptions().getPartialFilterExpression() != null));
    }

    @Test
    @DisplayName("processed event: every index keeps the name it has in the databases that already exist")
    void processedEventIndexes() {
        ProcessedEventIndexes declared = new ProcessedEventIndexes();

        assertEquals(ProcessedEventMongoRepositoryAdapter.COLLECTION_NAME, declared.collection());
        assertEquals(List.of("connectionId_1_eventId_1", "processedAt_ttl"), names(declared, index -> true));
        assertEquals(List.of("connectionId_1_eventId_1"), names(declared, index -> index.getOptions().isUnique()));
        assertEquals(List.of("processedAt_ttl"), names(declared, index -> index.getOptions().getExpireAfter(TimeUnit.SECONDS) != null));
    }
}
