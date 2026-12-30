package com.course.krch.fileconverter.event;

import java.util.UUID;

public record FileUploadedEvent(
        UUID fileId,
        String bucket,
        String key
) {
}
