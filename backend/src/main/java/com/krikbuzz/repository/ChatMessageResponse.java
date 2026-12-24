package com.krikbuzz.chat.dto;

import com.krikbuzz.entity.ChatMessage;

import java.time.LocalDateTime;

public record ChatMessageResponse(
        Long id,
        Long matchId,
        Long senderId,
        String senderEmail,
        String content,
        LocalDateTime createdAt
) {
    public static ChatMessageResponse from(ChatMessage message) {
        return new ChatMessageResponse(
                message.getId(),
                message.getMatchId(),
                message.getSenderId(),
                message.getSenderEmail(),
                message.getContent(),
                message.getCreatedAt()
        );
    }
}