package com.course.krch.fileconverter.consumer;

import com.course.krch.fileconverter.event.FileUploadedEvent;
import com.course.krch.fileconverter.saga.ConversionSagaHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ConvertFileConsumer {

    private final ConversionSagaHandler handler;

    @KafkaListener(
            groupId = "${kafka.consumer-group}",
            topics = "${kafka.in-topic}"
    )
    public void on(FileUploadedEvent event){
        handler.handle(event);
    }
}
