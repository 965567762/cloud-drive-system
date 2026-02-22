package com.clouddrive.controller;

import com.clouddrive.dto.ChatMessageDTO;
import com.clouddrive.security.JwtTokenProvider;
import com.clouddrive.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    private final JwtTokenProvider jwtTokenProvider;

    /**
     * 发送消息接口
     * 发送消息给AI客服，获取AI的回复，支持会话ID保持上下文
     */
    @PostMapping("/send")
    public ResponseEntity<ChatMessageDTO> sendMessage(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody Map<String, String> request) {

        Long userId = getUserIdFromToken(authHeader);
        String sessionId = request.get("sessionId");
        String message = request.get("message");

        ChatMessageDTO response = chatService.sendMessage(userId, sessionId, message);
        return ResponseEntity.ok(response);
    }

    /**
     * 发送消息接口（流式）
     * 发送消息给AI客服，通过SSE流式获取AI的回复
     */
    @PostMapping(value = "/send/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter sendMessageStream(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody Map<String, String> request) {

        Long userId = getUserIdFromToken(authHeader);
        String sessionId = request.get("sessionId");
        String message = request.get("message");

        return chatService.sendMessageStream(userId, sessionId, message);
    }

    /**
     * 发送消息接口（Flux流式）
     * 使用Flux返回流式响应，参考Flux实例实现
     */
    @PostMapping(value = "/send/flux", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> sendMessageStreamFlux(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody Map<String, String> request) {

        Long userId = getUserIdFromToken(authHeader);
        String sessionId = request.get("sessionId");
        String message = request.get("message");

        return chatService.sendMessageStreamFlux(userId, sessionId, message);
    }

    /**
     * 获取聊天历史接口
     * 获取指定会话或全部会话的聊天历史记录
     */
    @GetMapping("/history")
    public ResponseEntity<List<ChatMessageDTO>> getChatHistory(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestParam(required = false) String sessionId) {

        Long userId = getUserIdFromToken(authHeader);
        List<ChatMessageDTO> history = chatService.getChatHistory(userId, sessionId);
        return ResponseEntity.ok(history);
    }

    /**
     * 清除聊天记录接口
     * 清除指定会话或全部会话的聊天记录
     */
    @DeleteMapping("/history")
    public ResponseEntity<Map<String, String>> clearChatHistory(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestParam(required = false) String sessionId) {

        Long userId = getUserIdFromToken(authHeader);

        if (sessionId != null && !sessionId.isEmpty()) {
            chatService.clearSessionHistory(userId, sessionId);
        } else {
            chatService.clearChatHistory(userId);
        }

        return ResponseEntity.ok(Map.of("message", "聊天记录已清除"));
    }

    private Long getUserIdFromToken(String authHeader) {
        if (authHeader == null || authHeader.isEmpty()) {
            return null;
        }
        String token = authHeader.replace("Bearer ", "");
        return jwtTokenProvider.getUserIdFromToken(token);
    }
}
