package com.course.krch.fileconverter.saga;

import com.course.krch.fileconverter.conversion.ConversionService;
import com.course.krch.fileconverter.event.FileConvertFailedEvent;
import com.course.krch.fileconverter.event.FileConvertedEvent;
import com.course.krch.fileconverter.event.FileUploadedEvent;
import com.course.krch.fileconverter.exception.conversion.ConversionException;
import com.course.krch.fileconverter.outbox.EventPublisher;
import com.course.krch.fileconverter.inbox.InboxRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ConversionSagaHandler {

    private final InboxRepository inboxRepository;
    private final EventPublisher eventPublisher;
    private final ConversionService conversionService;
    private final TransactionTemplate transactionTemplate;

    public void handle(FileUploadedEvent event) {
        if (inboxRepository.existsById(event.fileId())) {
            return;
        }

        try {
            String convertedKey = conversionService.convert(event.fileId(), event.bucket(), event.key());
            saveAndPublish(event.fileId(), new FileConvertedEvent(event.fileId(), event.bucket(), convertedKey));
        } catch (ConversionException e) {
            saveAndPublish(event.fileId(), new FileConvertFailedEvent(event.fileId(), e.getMessage()));
        }
    }

    private void saveAndPublish(UUID fileId, Object outcomeEvent) {
        transactionTemplate.executeWithoutResult(status -> {
            if (inboxRepository.insertIfNotExists(fileId)) {
                eventPublisher.publish("converter-events", fileId.toString(), outcomeEvent);
            }
        });
    }
}
