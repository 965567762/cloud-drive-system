package com.clouddrive.controller;

import com.clouddrive.dto.ChatMessageDTO;
import com.clouddrive.service.ChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.util.Map;

@Slf4j
@Controller
@RequiredArgsConstructor
public class ChatWebSocketHandler {

    private final ChatService chatService;

    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/chat/{userId}")
    @SendTo("/topic/chat/{userId}")
    public ChatMessageDTO handleChatMessage(
            @DestinationVariable Long userId,
            Map<String, String> message) {

        String sessionId = message.get("sessionId");
        String content = message.get("message");

        log.info("Received chat message from user {}: {}", userId, content);

        ChatMessageDTO response = chatService.sendMessage(userId, sessionId, content);

        return response;
    }

    @MessageMapping("/chat/typing/{userId}")
    public void handleTypingIndicator(
            @DestinationVariable Long userId,
            Map<String, Object> data) {

        messagingTemplate.convertAndSend(
                "/topic/chat/" + userId,
                Map.of("type", "typing", "isTyping", data.get("isTyping"))
        );
    }
}
