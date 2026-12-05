package com.devguideai.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import com.devguideai.exception.InvalidDocumentException;

class DocumentServiceValidationTest {

    private DocumentService createService() {
        return new DocumentService(
                null,
                null,
                null,
                null,
                1024
        );
    }

    @Test
    void shouldRejectNullFile() {
        DocumentService service = createService();

        InvalidDocumentException exception = assertThrows(
                InvalidDocumentException.class,
                () -> service.upload(1L, null, "TECHNOLOGY")
        );

        assertEquals(
                "Please select a non-empty file.",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectEmptyFile() {
        DocumentService service = createService();

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "empty.txt",
                "text/plain",
                new byte[0]
        );

        InvalidDocumentException exception = assertThrows(
                InvalidDocumentException.class,
                () -> service.upload(1L, file, "TECHNOLOGY")
        );

        assertEquals(
                "Please select a non-empty file.",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectOversizedFile() {
        DocumentService service = createService();

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "large.txt",
                "text/plain",
                new byte[1025]
        );

        InvalidDocumentException exception = assertThrows(
                InvalidDocumentException.class,
                () -> service.upload(1L, file, "TECHNOLOGY")
        );

        assertEquals(
                "File size exceeds the 10 MB limit.",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectUnsupportedFileExtension() {
        DocumentService service = createService();

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "program.exe",
                "application/octet-stream",
                "test".getBytes()
        );

        InvalidDocumentException exception = assertThrows(
                InvalidDocumentException.class,
                () -> service.upload(1L, file, "TECHNOLOGY")
        );

        assertEquals(
                "Only PDF, TXT and Markdown files are supported.",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectInvalidPdfSignature() {
        DocumentService service = createService();

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "fake.pdf",
                "application/pdf",
                "This is not a PDF".getBytes()
        );

        InvalidDocumentException exception = assertThrows(
                InvalidDocumentException.class,
                () -> service.upload(1L, file, "TECHNOLOGY")
        );

        assertEquals(
                "The uploaded file does not have a valid PDF signature.",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectBinaryContentInTextFile() {
        DocumentService service = createService();

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "binary.txt",
                "text/plain",
                new byte[] {65, 66, 0, 67}
        );

        InvalidDocumentException exception = assertThrows(
                InvalidDocumentException.class,
                () -> service.upload(1L, file, "TECHNOLOGY")
        );

        assertEquals(
                "The uploaded text file contains binary data.",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectInvalidDomain() {
        DocumentService service = createService();

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "valid.txt",
                "text/plain",
                "Valid test content".getBytes()
        );

        InvalidDocumentException exception = assertThrows(
                InvalidDocumentException.class,
                () -> service.upload(1L, file, "INVALID_DOMAIN")
        );

        assertEquals(
                "Invalid domain. Allowed values: TECHNOLOGY, EDUCATION, CAREER, BUSINESS_HR, GENERAL.",
                exception.getMessage()
        );
    }
}