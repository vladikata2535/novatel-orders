package com.vdobrev.novatel.notification.persistence;

import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, UUID> {

    @Modifying
    @Query(value = """
            insert into processed_event (event_id, processed_at)
            values (:eventId, :processedAt)
            on conflict do nothing
            """, nativeQuery = true)
    int insertIfAbsent(UUID eventId, Instant processedAt);
}
