package com.devguideai.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devguideai.entity.DocumentDomain;

@Service
public class DocumentEmbeddingService {

    private final DocumentChunkingService chunkingService;
    private final VectorStore vectorStore;
    private final JdbcTemplate jdbcTemplate;

    public DocumentEmbeddingService(
            DocumentChunkingService chunkingService,
            VectorStore vectorStore,
            JdbcTemplate jdbcTemplate) {

        this.chunkingService = chunkingService;
        this.vectorStore = vectorStore;
        this.jdbcTemplate = jdbcTemplate;
    }

    public int embedDocument(com.devguideai.entity.Document document) {

        List<String> chunks = chunkingService.split(
                document.getExtractedText()
        );

        if (chunks.isEmpty()) {
            throw new IllegalStateException(
                    "No text chunks were generated for document "
                    + document.getId()
            );
        }

        List<Document> vectorDocuments = new ArrayList<>();

        for (int index = 0; index < chunks.size(); index++) {

            Map<String, Object> metadata = new HashMap<>();

            metadata.put("ownerId", document.getOwnerId());
            metadata.put("documentId", document.getId());
            metadata.put("domain", document.getDomain().name());
            metadata.put("filename", document.getOriginalFilename());
            metadata.put("chunkIndex", index);

            vectorDocuments.add(
                    new Document(chunks.get(index), metadata)
            );
        }

        vectorStore.add(vectorDocuments);

        return chunks.size();
    }

    @Transactional
    public void deleteDocumentVectors(Long ownerId, Long documentId) {

        jdbcTemplate.update(
                """
                DELETE FROM vector_store
                WHERE metadata ->> 'ownerId' = ?
                  AND metadata ->> 'documentId' = ?
                """,
                ownerId.toString(),
                documentId.toString()
        );
    }
}