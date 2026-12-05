package com.devguideai.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import com.devguideai.exception.DocumentStorageException;

class DocumentStorageServiceTest {

    @TempDir
    Path tempDir;

    private DocumentStorageService createService() {
        return new DocumentStorageService(
                tempDir.resolve("documents").toString()
        );
    }

    @Test
    void shouldStoreUploadedFile() throws Exception {
        DocumentStorageService service = createService();

        byte[] content = "DevGuide AI test document"
                .getBytes(StandardCharsets.UTF_8);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.txt",
                "text/plain",
                content
        );

        String storedFilename = service.store(file);

        Path storedPath = service.load(storedFilename);

        assertTrue(Files.exists(storedPath));
        assertEquals(
                "DevGuide AI test document",
                Files.readString(storedPath)
        );
    }

    @Test
    void shouldLoadStoredFilePath() throws Exception {
        DocumentStorageService service = createService();

        String filename = "test-document.txt";
        Path expectedPath = tempDir.resolve("documents").resolve(filename);

        Files.writeString(expectedPath, "Test content");

        assertEquals(expectedPath.toAbsolutePath().normalize(),
                service.load(filename));
    }

    @Test
    void shouldDeleteExistingFile() throws Exception {
        DocumentStorageService service = createService();

        String filename = "delete-test.txt";
        Path file = tempDir.resolve("documents").resolve(filename);

        Files.writeString(file, "Delete this file");

        service.delete(filename);

        assertFalse(Files.exists(file));
    }

    @Test
    void shouldNotFailWhenDeletingMissingFile() {
        DocumentStorageService service = createService();

        service.delete("missing-file.txt");
    }

    @Test
    void shouldRejectPathTraversal() {
        DocumentStorageService service = createService();

        assertThrows(
                DocumentStorageException.class,
                () -> service.load("../outside.txt")
        );
    }
}