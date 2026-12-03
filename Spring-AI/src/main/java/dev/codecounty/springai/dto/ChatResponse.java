package dev.codecounty.springai.dto;

public record ChatResponse(
        String conversationId,
        String response
) {}