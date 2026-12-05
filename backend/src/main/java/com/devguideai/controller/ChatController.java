package com.devguideai.controller;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devguideai.dto.ChatAskRequest;
import com.devguideai.dto.ChatAskResponse;
import com.devguideai.service.ChatService;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/ask")
    public ResponseEntity<ChatAskResponse> ask(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ChatAskRequest request) {

        return ResponseEntity.ok(
                chatService.ask(getUserId(jwt), request)
        );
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
            }
            catch (NumberFormatException exception) {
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