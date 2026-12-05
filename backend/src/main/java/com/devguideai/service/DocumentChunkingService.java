package com.devguideai.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class DocumentChunkingService {

    private final int chunkSize;
    private final int chunkOverlap;

    public DocumentChunkingService(
            @Value("${app.documents.chunk-size:1200}") int chunkSize,
            @Value("${app.documents.chunk-overlap:150}") int chunkOverlap) {

        if (chunkSize < 100) {
            throw new IllegalArgumentException("Chunk size must be at least 100.");
        }

        if (chunkOverlap < 0 || chunkOverlap >= chunkSize) {
            throw new IllegalArgumentException(
                    "Chunk overlap must be non-negative and smaller than chunk size."
            );
        }

        this.chunkSize = chunkSize;
        this.chunkOverlap = chunkOverlap;
    }

    public List<String> split(String text) {

        if (text == null || text.isBlank()) {
            return List.of();
        }

        List<String> chunks = new ArrayList<>();

        int start = 0;
        int length = text.length();

        while (start < length) {

            int end = Math.min(start + chunkSize, length);

            if (end < length) {

                int paragraphBoundary = text.lastIndexOf("\n", end);

                if (paragraphBoundary > start + chunkSize / 2) {
                    end = paragraphBoundary;
                } else {

                    int wordBoundary = text.lastIndexOf(" ", end);

                    if (wordBoundary > start + chunkSize / 2) {
                        end = wordBoundary;
                    }
                }
            }

            String chunk = text.substring(start, end).trim();

            if (!chunk.isBlank()) {
                chunks.add(chunk);
            }

            if (end >= length) {
                break;
            }

            start = Math.max(start + 1, end - chunkOverlap);

            while (start < length && Character.isWhitespace(text.charAt(start))) {
                start++;
            }
        }

        return List.copyOf(chunks);
    }
}