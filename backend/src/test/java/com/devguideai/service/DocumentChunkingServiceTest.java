package com.devguideai.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class DocumentChunkingServiceTest {

    @Test
    void shouldReturnEmptyListForNullInput() {

        DocumentChunkingService service =
                new DocumentChunkingService(1200, 150);

        assertTrue(service.split(null).isEmpty());
    }

    @Test
    void shouldReturnEmptyListForBlankInput() {

        DocumentChunkingService service =
                new DocumentChunkingService(1200, 150);

        assertTrue(service.split("   \n  ").isEmpty());
    }

    @Test
    void shouldReturnSingleChunkForShortText() {

        DocumentChunkingService service =
                new DocumentChunkingService(1200, 150);

        List<String> chunks = service.split("Hello DevGuide AI");

        assertEquals(1, chunks.size());
        assertEquals("Hello DevGuide AI", chunks.get(0));
    }

    @Test
    void shouldSplitLongTextIntoChunksWithExpectedOverlap() {

        DocumentChunkingService service =
                new DocumentChunkingService(100, 20);

        String text = "a".repeat(260);

        List<String> chunks = service.split(text);

        assertEquals(3, chunks.size());

        assertEquals(text.substring(0, 100), chunks.get(0));
        assertEquals(text.substring(80, 180), chunks.get(1));
        assertEquals(text.substring(160, 260), chunks.get(2));
    }

    @Test
    void shouldRejectChunkSizeBelowMinimum() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new DocumentChunkingService(99, 10)
        );
    }

    @Test
    void shouldRejectNegativeOverlap() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new DocumentChunkingService(1200, -1)
        );
    }

    @Test
    void shouldRejectOverlapGreaterThanOrEqualToChunkSize() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new DocumentChunkingService(1200, 1200)
        );
    }
}