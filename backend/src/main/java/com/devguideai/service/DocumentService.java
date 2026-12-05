package com.devguideai.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.devguideai.dto.DocumentResponse;
import com.devguideai.dto.DocumentTextResponse;
import com.devguideai.entity.Document;
import com.devguideai.entity.DocumentDomain;
import com.devguideai.exception.DocumentNotFoundException;
import com.devguideai.exception.DocumentStorageException;
import com.devguideai.exception.InvalidDocumentException;
import com.devguideai.repository.DocumentRepository;

@Service
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final DocumentStorageService storageService;
    private final DocumentTextExtractionService textExtractionService;
    private final DocumentEmbeddingService embeddingService;
    private final long maxFileSize;

    public DocumentService(
            DocumentRepository documentRepository,
            DocumentStorageService storageService,
            DocumentTextExtractionService textExtractionService,
            DocumentEmbeddingService embeddingService,
            @Value("${app.documents.max-file-size-bytes:10485760}")
            long maxFileSize) {

        this.documentRepository = documentRepository;
        this.storageService = storageService;
        this.textExtractionService = textExtractionService;
        this.embeddingService = embeddingService;
        this.maxFileSize = maxFileSize;
    }

    @Transactional
    public DocumentResponse upload(
            Long ownerId,
            MultipartFile file,
            String domainValue) {

        validateFile(file);

        DocumentDomain domain = parseDomain(domainValue);

        String originalFilename = sanitizeFilename(
                file.getOriginalFilename()
        );

        String contentType = determineContentType(originalFilename);

        String storedFilename = storageService.store(file);

        try {
            Path storedPath = storageService.load(storedFilename);

            String extractedText = textExtractionService.extract(
                    storedPath,
                    originalFilename
            );

            Document document = new Document(
                    ownerId,
                    originalFilename,
                    storedFilename,
                    contentType,
                    file.getSize(),
                    domain
            );

            document.markProcessed(extractedText);

            Document savedDocument = documentRepository.saveAndFlush(document);

            // Generate and store vector embeddings for all chunks.
            embeddingService.embedDocument(savedDocument);

            return DocumentResponse.from(savedDocument);

        } catch (RuntimeException exception) {

            try {
                storageService.delete(storedFilename);
            } catch (RuntimeException cleanupException) {
                exception.addSuppressed(cleanupException);
            }

            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> getMyDocuments(Long ownerId) {

        return documentRepository
                .findAllByOwnerIdOrderByUploadedAtDesc(ownerId)
                .stream()
                .map(DocumentResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public DocumentResponse getDocument(Long ownerId, Long documentId) {

        return DocumentResponse.from(
                findOwnedDocument(ownerId, documentId)
        );
    }

    @Transactional(readOnly = true)
    public DocumentTextResponse getExtractedText(
            Long ownerId,
            Long documentId) {

        Document document = findOwnedDocument(ownerId, documentId);

        if (document.getExtractedText() == null) {
            throw new InvalidDocumentException(
                    "Text extraction has not been completed for this document."
            );
        }

        return DocumentTextResponse.from(document);
    }

    @Transactional(readOnly = true)
    public DownloadedDocument download(Long ownerId, Long documentId) {

        Document document = findOwnedDocument(ownerId, documentId);

        try {
            Path path = storageService.load(document.getStoredFilename());

            if (!Files.exists(path) || !Files.isRegularFile(path)) {
                throw new DocumentNotFoundException();
            }

            Resource resource = new UrlResource(path.toUri());

            return new DownloadedDocument(
                    resource,
                    document.getOriginalFilename(),
                    document.getContentType()
            );

        } catch (IOException exception) {
            throw new DocumentStorageException(
                    "The document could not be read.",
                    exception
            );
        }
    }

    @Transactional
    public void deleteDocument(Long ownerId, Long documentId) {

        Document document = findOwnedDocument(ownerId, documentId);

        // Remove the corresponding vector chunks as well.
        embeddingService.deleteDocumentVectors(ownerId, documentId);

        storageService.delete(document.getStoredFilename());

        documentRepository.delete(document);
    }

    private Document findOwnedDocument(Long ownerId, Long documentId) {

        return documentRepository
                .findByIdAndOwnerId(documentId, ownerId)
                .orElseThrow(DocumentNotFoundException::new);
    }

    private void validateFile(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new InvalidDocumentException(
                    "Please select a non-empty file."
            );
        }

        if (file.getSize() > maxFileSize) {
            throw new InvalidDocumentException(
                    "File size exceeds the 10 MB limit."
            );
        }

        String filename = file.getOriginalFilename();

        if (filename == null || filename.isBlank()) {
            throw new InvalidDocumentException(
                    "A valid filename is required."
            );
        }

        String lowerFilename = filename.toLowerCase(Locale.ROOT);

        boolean allowedExtension =
                lowerFilename.endsWith(".pdf")
                || lowerFilename.endsWith(".txt")
                || lowerFilename.endsWith(".md")
                || lowerFilename.endsWith(".markdown");

        if (!allowedExtension) {
            throw new InvalidDocumentException(
                    "Only PDF, TXT and Markdown files are supported."
            );
        }

        try {
            byte[] bytes = file.getBytes();

            if (lowerFilename.endsWith(".pdf")) {

                if (bytes.length < 5
                        || bytes[0] != '%'
                        || bytes[1] != 'P'
                        || bytes[2] != 'D'
                        || bytes[3] != 'F'
                        || bytes[4] != '-') {

                    throw new InvalidDocumentException(
                            "The uploaded file does not have a valid PDF signature."
                    );
                }

            } else {

                for (byte value : bytes) {
                    if (value == 0) {
                        throw new InvalidDocumentException(
                                "The uploaded text file contains binary data."
                        );
                    }
                }
            }

        } catch (IOException exception) {
            throw new InvalidDocumentException(
                    "The uploaded file could not be inspected."
            );
        }
    }

    private String sanitizeFilename(String filename) {

        String normalized = filename.replace('\\', '/');

        String safeName = normalized.substring(
                normalized.lastIndexOf('/') + 1
        );

        safeName = safeName.replaceAll(
                "[^a-zA-Z0-9._ -]",
                "_"
        ).trim();

        if (safeName.isBlank() || safeName.length() > 255) {
            throw new InvalidDocumentException(
                    "The filename is invalid or too long."
            );
        }

        return safeName;
    }

    private String determineContentType(String filename) {

        String lower = filename.toLowerCase(Locale.ROOT);

        if (lower.endsWith(".pdf")) {
            return MediaType.APPLICATION_PDF_VALUE;
        }

        if (lower.endsWith(".md") || lower.endsWith(".markdown")) {
            return "text/markdown";
        }

        return MediaType.TEXT_PLAIN_VALUE;
    }

    private DocumentDomain parseDomain(String domainValue) {

        if (domainValue == null || domainValue.isBlank()) {
            return DocumentDomain.GENERAL;
        }

        try {
            return DocumentDomain.valueOf(
                    domainValue.trim().toUpperCase(Locale.ROOT)
            );

        } catch (IllegalArgumentException exception) {
            throw new InvalidDocumentException(
                    "Invalid domain. Allowed values: TECHNOLOGY, EDUCATION, CAREER, BUSINESS_HR, GENERAL."
            );
        }
    }

    public record DownloadedDocument(
            Resource resource,
            String filename,
            String contentType
    ) {
    }
}