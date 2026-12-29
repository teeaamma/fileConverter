package com.course.krch.fileconverter.outbox;

public record OutboxMessage(
        Long id,
        String topic,
        String key,
        String payloadType,
        String payload
) {
}
