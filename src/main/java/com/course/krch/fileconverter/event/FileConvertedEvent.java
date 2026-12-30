package com.course.krch.fileconverter.event;

import java.util.UUID;

public record FileConvertedEvent(
        UUID fileId,
        String bucket,
        String key
) {
}
