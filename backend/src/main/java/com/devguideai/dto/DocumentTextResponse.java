package com.devguideai.dto;

import java.time.Instant;

import com.devguideai.entity.Document;

public record DocumentTextResponse(
        Long documentId,
        String filename,
        String domain,
        String extractedText,
        Integer characterCount,
        Instant processedAt
) {

    public static DocumentTextResponse from(Document document) {

        String text = document.getExtractedText();

        return new DocumentTextResponse(
                document.getId(),
                document.getOriginalFilename(),
                document.getDomain().name(),
                text,
                text == null ? 0 : text.length(),
                document.getProcessedAt()
        );
    }
}