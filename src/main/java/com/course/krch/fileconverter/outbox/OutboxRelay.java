package com.course.krch.fileconverter.outbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
@Slf4j
@RequiredArgsConstructor
public class OutboxRelay {

    private static final String EVENT_PACKAGE = "com.course.krch.fileconverter.event";
    private static final int BATCH_SIZE = 100;
    private static final long SEND_TIMEOUT_SECONDS = 10;

    private final OutboxRepository outboxRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final JsonMapper jsonMapper;
    private final TransactionTemplate transactionTemplate;

    @Scheduled(fixedDelayString = "${outbox.relay.interval:500}")
    public void relay() {
        try{
            transactionTemplate.execute(status -> relayBatch());
        } catch (RuntimeException e) {
            log.warn("Не удалось обработать пакет сообщений", e);
        }
    }

    private int relayBatch(){
        List<OutboxMessage> batch = outboxRepository.fetchBatch(BATCH_SIZE);
        for (OutboxMessage message : batch) {
            send(message);
            outboxRepository.markAsProcessed(message.id());
        }
        return batch.size();
    }

    private void send(OutboxMessage message) {
        try {
            if (!message.payloadType().startsWith(EVENT_PACKAGE))
                throw new IllegalStateException("Недопустимый тип события: " + message.payloadType());
            Object event = jsonMapper.readValue(message.payload(), Class.forName(message.payloadType()));
            kafkaTemplate.send(message.topic(), message.key(), event).get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new IllegalStateException("Невозможно опубликовать сообщение " + message.id(), e);
        }
    }
}
