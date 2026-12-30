package com.course.krch.fileconverter.outbox;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class OutboxRepository {

    private final JdbcClient jdbc;

    public void append(String topic, String key, String payloadType, String payload) {
        jdbc.sql("INSERT INTO outbox (topic, message_key, payload_type, payload) VALUES (:topic, :message_key, :payload_type, :payload::jsonb)")
                .param("topic", topic)
                .param("message_key", key)
                .param("payload_type", payloadType)
                .param("payload", payload)
                .update();
    }

    public List<OutboxMessage> fetchBatch(int limit) {
        return jdbc.sql("""
                SELECT id, topic, message_key, payload_type, payload
                FROM outbox
                WHERE published_at IS NULL
                ORDER BY id
                LIMIT :limit
                FOR UPDATE SKIP LOCKED
                """)
                .param("limit", limit)
                .query((rs, rowNum) -> new OutboxMessage(
                        rs.getObject("id", Long.class),
                        rs.getString("topic"),
                        rs.getString("message_key"),
                        rs.getString("payload_type"),
                        rs.getString("payload")
                ))
                .list();
    }

    public void markAsProcessed(Long id) {
        jdbc.sql("UPDATE outbox SET published_at = now() WHERE id = :id")
                .param("id", id)
                .update();
    }
}
