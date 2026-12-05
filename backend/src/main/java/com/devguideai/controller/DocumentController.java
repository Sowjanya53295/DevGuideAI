package com.devguideai.controller;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.devguideai.dto.DocumentResponse;
import com.devguideai.dto.DocumentTextResponse;
import com.devguideai.service.DocumentService;
import com.devguideai.service.DocumentService.DownloadedDocument;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentResponse> upload(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "domain", required = false) String domain) {

        Long ownerId = getUserId(jwt);

        DocumentResponse response = documentService.upload(
                ownerId,
                file,
                domain
        );

        return ResponseEntity.status(201).body(response);
    }

    @GetMapping
    public ResponseEntity<List<DocumentResponse>> getMyDocuments(
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(
                documentService.getMyDocuments(getUserId(jwt))
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<DocumentResponse> getDocument(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        return ResponseEntity.ok(
                documentService.getDocument(getUserId(jwt), id)
        );
    }

    @GetMapping("/{id}/text")
    public ResponseEntity<DocumentTextResponse> getExtractedText(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        return ResponseEntity.ok(
                documentService.getExtractedText(getUserId(jwt), id)
        );
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        DownloadedDocument document = documentService.download(
                getUserId(jwt),
                id
        );

        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(document.filename(), StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(document.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(document.resource());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDocument(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long id) {

        documentService.deleteDocument(getUserId(jwt), id);

        return ResponseEntity.noContent().build();
    }

    private Long getUserId(Jwt jwt) {

        if (jwt == null) {
            throw new IllegalStateException(
                    "Authenticated user information is unavailable."
            );
        }

        Object claim = jwt.getClaims().get("userId");

        if (claim instanceof Number number) {
            return number.longValue();
        }

        if (claim instanceof String value) {
            try {
                return Long.parseLong(value);
            } catch (NumberFormatException exception) {
                throw new IllegalStateException(
                        "Authenticated user identifier is invalid."
                );
            }
        }

        throw new IllegalStateException(
                "Authenticated user identifier is missing."
        );
    }
}