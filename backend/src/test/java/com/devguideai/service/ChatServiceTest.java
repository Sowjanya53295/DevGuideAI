package com.devguideai.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import com.devguideai.dto.ChatAskRequest;
import com.devguideai.dto.ChatAskResponse;
import com.devguideai.service.ChatService;

class ChatServiceTest {

    private ChatClient.Builder chatClientBuilder;
    private ChatClient chatClient;
    private VectorStore vectorStore;
    private EmbeddingModel embeddingModel;

    private ChatService chatService;

    @BeforeEach
    void setUp() {
        chatClientBuilder = mock(ChatClient.Builder.class);
        chatClient = mock(ChatClient.class, RETURNS_DEEP_STUBS);
        vectorStore = mock(VectorStore.class);
        embeddingModel = mock(EmbeddingModel.class);

        when(chatClientBuilder.build()).thenReturn(chatClient);

        chatService = new ChatService(
                chatClientBuilder,
                vectorStore,
                embeddingModel,
                5,
                0.70,
                "gemini-embedding-001",
                3
        );
    }

    private void mockValidEmbedding() {
        Embedding embedding = mock(Embedding.class);

        when(embedding.getOutput()).thenReturn(
                new float[] { 0.1f, 0.2f, 0.3f }
        );

        EmbeddingResponse response = mock(EmbeddingResponse.class);

        when(response.getResults()).thenReturn(List.of(embedding));

        when(embeddingModel.call(any(EmbeddingRequest.class)))
                .thenReturn(response);
    }

    @Test
    void shouldReturnFallbackWhenNoRelevantDocumentsAreFound() {
        mockValidEmbedding();

        when(vectorStore.similaritySearch(
                any(float[].class),
                any(SearchRequest.class)
        )).thenReturn(List.of());

        ChatAskResponse response = chatService.ask(
                42L,
                new ChatAskRequest("What is Java?", "TECHNOLOGY")
        );

        assertNotNull(response.answer());
        assertTrue(response.answer().contains(
                "I could not find relevant information"
        ));
        assertEquals(0, response.retrievedChunks());
        assertTrue(response.sources().isEmpty());
    }

    @Test
    void shouldRejectMissingEmbeddingResponse() {
        when(embeddingModel.call(any(EmbeddingRequest.class)))
                .thenReturn(null);

        assertThrows(
                IllegalStateException.class,
                () -> chatService.ask(
                        42L,
                        new ChatAskRequest("What is Java?", "TECHNOLOGY")
                )
        );
    }

    @Test
    void shouldRejectEmptyEmbeddingResults() {
        EmbeddingResponse response = mock(EmbeddingResponse.class);

        when(response.getResults()).thenReturn(List.of());

        when(embeddingModel.call(any(EmbeddingRequest.class)))
                .thenReturn(response);

        assertThrows(
                IllegalStateException.class,
                () -> chatService.ask(
                        42L,
                        new ChatAskRequest("What is Java?", "TECHNOLOGY")
                )
        );
    }

    @Test
    void shouldRejectInvalidEmbeddingDimensions() {
        Embedding embedding = mock(Embedding.class);

        when(embedding.getOutput()).thenReturn(
                new float[] { 0.1f, 0.2f }
        );

        EmbeddingResponse response = mock(EmbeddingResponse.class);

        when(response.getResults()).thenReturn(List.of(embedding));

        when(embeddingModel.call(any(EmbeddingRequest.class)))
                .thenReturn(response);

        assertThrows(
                IllegalStateException.class,
                () -> chatService.ask(
                        42L,
                        new ChatAskRequest("What is Java?", "TECHNOLOGY")
                )
        );
    }

    @Test
    void shouldReturnFallbackWhenRetrievedDocumentsHaveNoUsableSources() {
        mockValidEmbedding();

        Document document = new Document(
                "Some document content without source metadata.",
                Map.of()
        );

        when(vectorStore.similaritySearch(
                any(float[].class),
                any(SearchRequest.class)
        )).thenReturn(List.of(document));

        ChatAskResponse response = chatService.ask(
                42L,
                new ChatAskRequest("Explain this topic.", "GENERAL")
        );

        assertEquals("No usable document sources were found.",
                response.answer());
        assertEquals(1, response.retrievedChunks());
        assertTrue(response.sources().isEmpty());
    }

    @Test
    void shouldGenerateAnswerWithSourceCitation() {
        mockValidEmbedding();

        Document document = new Document(
                "Java is a programming language.",
                Map.of(
                        "documentId", 10L,
                        "filename", "java-guide.txt",
                        "domain", "TECHNOLOGY",
                        "chunkIndex", 0
                )
        );

        when(vectorStore.similaritySearch(
                any(float[].class),
                any(SearchRequest.class)
        )).thenReturn(List.of(document));

        when(chatClient.prompt()
                .system(anyString())
                .user(anyString())
                .call()
                .content())
                .thenReturn("Java is a programming language. [S1]");

        ChatAskResponse response = chatService.ask(
                42L,
                new ChatAskRequest("What is Java?", "TECHNOLOGY")
        );

        assertEquals(
                "Java is a programming language. [S1]",
                response.answer()
        );

        assertEquals(1, response.retrievedChunks());
        assertEquals(1, response.sources().size());

        assertEquals(10L, response.sources().get(0).documentId());
        assertEquals("java-guide.txt", response.sources().get(0).filename());
        assertEquals("TECHNOLOGY", response.sources().get(0).domain());
        assertEquals(0, response.sources().get(0).chunkIndex());
        assertEquals("[S1]", response.sources().get(0).citation());
    }

    @Test
    void shouldApplyOwnerAndDomainFiltersAndDeduplicateSources() {
        mockValidEmbedding();

        Document firstChunk = new Document(
                "Java is a programming language.",
                Map.of(
                        "documentId", 10L,
                        "filename", "java-guide.txt",
                        "domain", "TECHNOLOGY",
                        "chunkIndex", 0
                )
        );

        Document secondChunk = new Document(
                "Java supports object-oriented programming.",
                Map.of(
                        "documentId", 10L,
                        "filename", "java-guide.txt",
                        "domain", "TECHNOLOGY",
                        "chunkIndex", 1
                )
        );

        when(vectorStore.similaritySearch(
                any(float[].class),
                any(SearchRequest.class)
        )).thenReturn(List.of(firstChunk, secondChunk));

        when(chatClient.prompt()
                .system(anyString())
                .user(anyString())
                .call()
                .content())
                .thenReturn("Java supports object-oriented programming. [S1]");

        ChatAskResponse response = chatService.ask(
                42L,
                new ChatAskRequest("Explain Java.", "TECHNOLOGY")
        );

        ArgumentCaptor<SearchRequest> captor =
                ArgumentCaptor.forClass(SearchRequest.class);

        org.mockito.Mockito.verify(vectorStore).similaritySearch(
                any(float[].class),
                captor.capture()
        );

        assertNotNull(captor.getValue().getFilterExpression());

        String filter = captor.getValue()
                .getFilterExpression()
                .toString();

        assertTrue(filter.contains("Key[key=ownerId]"));
        assertTrue(filter.contains("Value[value=42]"));
        assertTrue(filter.contains("Key[key=domain]"));
        assertTrue(filter.contains("Value[value=TECHNOLOGY]"));
        assertTrue(filter.contains("type=AND"));

        assertEquals(2, response.retrievedChunks());
        assertEquals(1, response.sources().size());
        assertEquals(10L, response.sources().get(0).documentId());
        assertEquals("[S1]", response.sources().get(0).citation());
    }
}