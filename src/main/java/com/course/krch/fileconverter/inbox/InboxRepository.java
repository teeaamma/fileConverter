package com.course.krch.fileconverter.inbox;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class InboxRepository {

    private final JdbcClient jdbc;

    public boolean existsById(UUID id) {
        return jdbc.sql("SELECT EXISTS(SELECT 1 FROM inbox WHERE id = :id)")
                .param("id", id)
                .query(Boolean.class)
                .single();
    }

    public boolean insertIfNotExists(UUID id) {
        int inserted = jdbc.sql("INSERT INTO inbox (id) VALUES (:id) ON CONFLICT DO NOTHING")
                .param("id", id)
                .update();
        return inserted == 1;
    }
}
