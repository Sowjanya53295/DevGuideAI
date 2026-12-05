package com.devguideai.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.devguideai.dto.DocumentResponse;
import com.devguideai.dto.DocumentTextResponse;
import com.devguideai.entity.Document;
import com.devguideai.entity.DocumentDomain;
import com.devguideai.entity.DocumentStatus;
import com.devguideai.exception.DocumentNotFoundException;
import com.devguideai.exception.InvalidDocumentException;
import com.devguideai.repository.DocumentRepository;

class DocumentServiceOwnershipTest {

    private DocumentRepository documentRepository;
    private DocumentService documentService;

    private final Long ownerId = 1L;
    private final Long documentId = 10L;

    private Document document;

    @BeforeEach
    void setUp() {
        documentRepository = mock(DocumentRepository.class);

        documentService = new DocumentService(
                documentRepository,
                null,
                null,
                null,
                10485760
        );

        document = new Document(
                ownerId,
                "java-guide.txt",
                "stored-java-guide",
                "text/plain",
                100L,
                DocumentDomain.TECHNOLOGY
        );

        document.markProcessed("Java is a programming language.");
    }

    @Test
    void shouldReturnOwnDocument() {
        when(documentRepository.findByIdAndOwnerId(documentId, ownerId))
                .thenReturn(Optional.of(document));

        DocumentResponse response =
                documentService.getDocument(ownerId, documentId);

        assertEquals("java-guide.txt", response.originalFilename());
        assertEquals("TECHNOLOGY", response.domain());
        assertEquals("PROCESSED", response.status());
    }

    @Test
    void shouldPreventAnotherUserFromAccessingDocument() {
        Long anotherUserId = 2L;

        when(documentRepository.findByIdAndOwnerId(
                documentId, anotherUserId))
                .thenReturn(Optional.empty());

        assertThrows(
                DocumentNotFoundException.class,
                () -> documentService.getDocument(
                        anotherUserId, documentId)
        );
    }

    @Test
    void shouldThrowExceptionWhenDocumentDoesNotExist() {
        when(documentRepository.findByIdAndOwnerId(documentId, ownerId))
                .thenReturn(Optional.empty());

        assertThrows(
                DocumentNotFoundException.class,
                () -> documentService.getDocument(ownerId, documentId)
        );
    }

    @Test
    void shouldReturnExtractedTextForDocumentOwner() {
        when(documentRepository.findByIdAndOwnerId(documentId, ownerId))
                .thenReturn(Optional.of(document));

        DocumentTextResponse response =
                documentService.getExtractedText(ownerId, documentId);

        assertEquals(null, response.documentId());
        assertEquals("java-guide.txt", response.filename());
        assertEquals(
                "Java is a programming language.",
                response.extractedText()
        );
        assertEquals(31, response.characterCount());
    }

    @Test
    void shouldRejectDocumentWithoutExtractedText() {
        Document unprocessedDocument = new Document(
                ownerId,
                "pending.txt",
                "stored-pending",
                "text/plain",
                50L,
                DocumentDomain.GENERAL
        );

        when(documentRepository.findByIdAndOwnerId(documentId, ownerId))
                .thenReturn(Optional.of(unprocessedDocument));

        assertThrows(
                InvalidDocumentException.class,
                () -> documentService.getExtractedText(ownerId, documentId)
        );
    }
}