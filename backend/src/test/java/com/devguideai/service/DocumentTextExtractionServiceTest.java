package com.devguideai.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.devguideai.exception.InvalidDocumentException;

class DocumentTextExtractionServiceTest {

    @TempDir
    Path tempDir;

    private DocumentTextExtractionService extractionService;

    @BeforeEach
    void setUp() {
        extractionService = new DocumentTextExtractionService(2000000);
    }

    @Test
    void shouldExtractTextFileContent() throws IOException {
        Path file = tempDir.resolve("notes.txt");

        Files.writeString(
                file,
                "Java is a programming language.",
                StandardCharsets.UTF_8
        );

        String result = extractionService.extract(file, "notes.txt");

        assertEquals("Java is a programming language.", result);
    }

    @Test
    void shouldExtractMarkdownFileContent() throws IOException {
        Path file = tempDir.resolve("guide.md");

        Files.writeString(
                file,
                "# Spring Boot\n\nSpring Boot simplifies Java backend development.",
                StandardCharsets.UTF_8
        );

        String result = extractionService.extract(file, "guide.md");

        assertEquals(
                "# Spring Boot\n\nSpring Boot simplifies Java backend development.",
                result
        );
    }

    @Test
    void shouldRemoveBomAndNormalizeLineEndings() throws IOException {
        Path file = tempDir.resolve("formatted.txt");

        Files.writeString(
                file,
                "\uFEFFFirst line\r\nSecond line\rThird line",
                StandardCharsets.UTF_8
        );

        String result = extractionService.extract(file, "formatted.txt");

        assertEquals(
                "First line\nSecond line\nThird line",
                result
        );
    }

    @Test
    void shouldRejectBlankTextFile() throws IOException {
        Path file = tempDir.resolve("blank.txt");

        Files.writeString(
                file,
                "   \n   \t   ",
                StandardCharsets.UTF_8
        );

        assertThrows(
                InvalidDocumentException.class,
                () -> extractionService.extract(file, "blank.txt")
        );
    }

    @Test
    void shouldRejectTextExceedingCharacterLimit() throws IOException {
        DocumentTextExtractionService limitedService =
                new DocumentTextExtractionService(10);

        Path file = tempDir.resolve("large.txt");

        Files.writeString(
                file,
                "This text is longer than ten characters.",
                StandardCharsets.UTF_8
        );

        assertThrows(
                InvalidDocumentException.class,
                () -> limitedService.extract(file, "large.txt")
        );
    }

    @Test
    void shouldRejectInvalidPdf() throws IOException {
        Path file = tempDir.resolve("invalid.pdf");

        Files.writeString(
                file,
                "This is not a valid PDF document.",
                StandardCharsets.UTF_8
        );

        assertThrows(
                InvalidDocumentException.class,
                () -> extractionService.extract(file, "invalid.pdf")
        );
    }

    @Test
    void shouldRejectMissingFile() {
        Path file = tempDir.resolve("missing.txt");

        assertThrows(
                InvalidDocumentException.class,
                () -> extractionService.extract(file, "missing.txt")
        );
    }
}