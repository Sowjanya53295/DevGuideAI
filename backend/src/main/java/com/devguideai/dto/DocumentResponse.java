package com.devguideai.dto;

import java.time.Instant;

import com.devguideai.entity.Document;

public record DocumentResponse(
    Long id,
    String originalFilename,
    String contentType,
    Long fileSize,
    String domain,
    String status,
    Instant uploadedAt
) {

    public static DocumentResponse from(Document document) {
        return new DocumentResponse(
            document.getId(),
            document.getOriginalFilename(),
            document.getContentType(),
            document.getFileSize(),
            document.getDomain().name(),
            document.getStatus().name(),
            document.getUploadedAt()
        );
    }
}