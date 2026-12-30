package com.course.krch.fileconverter.outbox;

import com.course.krch.fileconverter.exception.OutboxPublishException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class EventPublisher {

    private final OutboxRepository outboxRepository;
    private final JsonMapper jsonMapper;

    @Transactional(propagation = Propagation.MANDATORY)
    public void publish(String topic, String key, Object event) {
        try {
            String payload = jsonMapper.writeValueAsString(event);
            outboxRepository.append(topic, key, event.getClass().getName(), payload);
        } catch (JacksonException e) {
            throw new OutboxPublishException(
                    "Не удалось сериализовать событие " + event.getClass().getSimpleName(), e
            );
        }
    }
}
