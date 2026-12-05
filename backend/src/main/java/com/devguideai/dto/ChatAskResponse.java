package com.devguideai.dto;

import java.util.List;

public record ChatAskResponse(
        String answer,
        List<ChatSource> sources,
        Integer retrievedChunks
) {
}