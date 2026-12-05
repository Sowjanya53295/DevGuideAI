package com.devguideai.dto;

public record ChatSource(
        Long documentId,
        String filename,
        String domain,
        Integer chunkIndex,
        String citation
) {
}