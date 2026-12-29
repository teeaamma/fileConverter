package com.course.krch.fileconverter.event;

import java.util.UUID;

public record FileConvertFailedEvent(
        UUID fileId,
        String errorMessage
) {
}