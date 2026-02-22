package com.clouddrive.service;

import com.clouddrive.dto.ChatMessageDTO;
import com.clouddrive.entity.ChatMessage;
import com.clouddrive.repository.ChatMessageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatMessageRepository chatMessageRepository;
    private final ChatClient chatClient;

    @Value("${spring.ai.openai.api-key:}")
    private String apiKey;

    private static final String SYSTEM_PROMPT = """
            你是一个专业的网盘系统智能客服助手。你的职责包括：
            1. 帮助用户解决文件上传/下载/分享相关的问题
            2. 指导用户使用文件同步和备份功能
            3. 解答存储空间和账户相关问题
            4. 提供文件预览和格式支持信息
            5. 协助处理账户安全和隐私设置

            请用友好、专业的语气回答用户问题。如果遇到技术问题无法解决，建议用户联系人工客服。
            """;

    @Transactional
    public ChatMessageDTO sendMessage(Long userId, String sessionId, String message) {
        ChatMessage userMsg = new ChatMessage();
        userMsg.setUserId(userId);
        userMsg.setSessionId(sessionId != null ? sessionId : UUID.randomUUID().toString());
        userMsg.setRole("user");
        userMsg.setContent(message);
        chatMessageRepository.save(userMsg);

        String response = generateAIResponse(userId, message);

        ChatMessage assistantMsg = new ChatMessage();
        assistantMsg.setUserId(userId);
        assistantMsg.setSessionId(userMsg.getSessionId());
        assistantMsg.setRole("assistant");
        assistantMsg.setContent(response);
        chatMessageRepository.save(assistantMsg);

        return toDTO(assistantMsg);
    }

    @Transactional
    public SseEmitter sendMessageStream(Long userId, String sessionId, String message) {
        SseEmitter emitter = new SseEmitter(60000L); // 60秒超时
        String finalSessionId = sessionId != null ? sessionId : UUID.randomUUID().toString();

        // 保存用户消息
        ChatMessage userMsg = new ChatMessage();
        userMsg.setUserId(userId);
        userMsg.setSessionId(finalSessionId);
        userMsg.setRole("user");
        userMsg.setContent(message);
        chatMessageRepository.save(userMsg);

        // 异步生成AI响应
        CompletableFuture.runAsync(() -> {
            try {
                StringBuilder fullResponse = new StringBuilder();

                // 如果没有配置API Key，返回预设回复
                if (chatClient == null || apiKey == null || apiKey.isEmpty()) {
                    String mockResponse = generateMockResponse(message);
                    sendChunk(emitter, mockResponse);
                    fullResponse.append(mockResponse);
                } else {
                    // 构建上下文
                    List<ChatMessage> history = chatMessageRepository
                            .findByUserIdAndSessionIdOrderByTimestampAsc(userId, finalSessionId);

                    List<Message> messages = new ArrayList<>();
                    messages.add(new SystemMessage(SYSTEM_PROMPT));

                    // 只取最近10条历史消息
                    int startIndex = Math.max(0, history.size() - 10);
                    for (int i = startIndex; i < history.size(); i++) {
                        ChatMessage msg = history.get(i);
                        if ("user".equals(msg.getRole())) {
                            messages.add(new UserMessage(msg.getContent()));
                        }
                    }

                    // 添加当前用户消息
                    messages.add(new UserMessage(message));

                    // 流式调用AI
                    chatClient.prompt()
                            .messages(messages)
                            .stream()
                            .content()
                            .subscribe(
                                    chunk -> {
                                        sendChunk(emitter, chunk);
                                        fullResponse.append(chunk);
                                    },
                                    error -> {
                                        log.error("流式响应错误", error);
                                        emitter.completeWithError(error);
                                    },
                                    () -> {
                                        // 保存完整的AI响应
                                        saveAssistantMessage(userId, finalSessionId, fullResponse.toString());
                                        emitter.complete();
                                    }
                            );
                }
            } catch (Exception e) {
                log.error("流式生成AI响应失败", e);
                emitter.completeWithError(e);
            }
        });

        return emitter;
    }

    private void sendChunk(SseEmitter emitter, String chunk) {
        try {
            // 按SSE格式发送数据：SseEmitter.event().data(内容)
            emitter.send(SseEmitter.event().data(chunk));
        } catch (IOException e) {
            log.error("发送SSE chunk失败", e);
            emitter.completeWithError(e);
        }
    }

    @Transactional
    private void saveAssistantMessage(Long userId, String sessionId, String content) {
        ChatMessage assistantMsg = new ChatMessage();
        assistantMsg.setUserId(userId);
        assistantMsg.setSessionId(sessionId);
        assistantMsg.setRole("assistant");
        assistantMsg.setContent(content);
        chatMessageRepository.save(assistantMsg);
    }

    private String generateAIResponse(Long userId, String userMessage) {
        try {
            // 如果没有配置OpenAI API Key，返回预设回复
            if (chatClient == null || apiKey == null || apiKey.isEmpty()) {
                return generateMockResponse(userMessage);
            }

            List<ChatMessage> history = chatMessageRepository
                    .findByUserIdAndSessionIdOrderByTimestampAsc(userId, getOrCreateSession(userId));

            StringBuilder context = new StringBuilder();
            context.append(SYSTEM_PROMPT).append("\n\n");

            for (ChatMessage msg : history) {
                if (msg.getRole().equals("user")) {
                    context.append("用户: ").append(msg.getContent()).append("\n");
                } else if (msg.getRole().equals("assistant")) {
                    context.append("客服: ").append(msg.getContent()).append("\n");
                }
            }

            context.append("用户: ").append(userMessage).append("\n客服: ");

            String response = chatClient.prompt()
                    .system(context.toString())
                    .user(userMessage)
                    .call()
                    .content();

            return response != null ? response : "抱歉，我暂时无法回答您的问题，请稍后再试。";
        } catch (Exception e) {
            log.error("AI响应生成失败", e);
            return "抱歉，服务暂时不可用。请稍后再试或联系人工客服。";
        }
    }

    private String generateMockResponse(String userMessage) {
        // 简单的关键词匹配返回预设回复
        String lowerMessage = userMessage.toLowerCase();

        if (lowerMessage.contains("上传") || lowerMessage.contains("upload")) {
            return "**关于文件上传**\n\n" +
                   "您可以在文件管理页面点击上传按钮，支持单文件或批量上传。\n\n" +
                   "- 最大支持1GB的单个文件\n" +
                   "- 支持多种文件格式\n\n" +
                   "如有问题，请检查网络连接或文件格式是否支持。";
        } else if (lowerMessage.contains("下载") || lowerMessage.contains("download")) {
            return "**关于文件下载**\n\n" +
                   "点击文件后的下载按钮即可下载。\n\n" +
                   "- 大文件下载可能需要一些时间\n" +
                   "- 请确保网络连接稳定\n\n" +
                   "如遇下载失败，请稍后重试。";
        } else if (lowerMessage.contains("分享") || lowerMessage.contains("share")) {
            return "**关于文件分享**\n\n" +
                   "点击文件后的分享按钮，可以创建公开或私密分享链接。\n\n" +
                   "- **公开分享**：无需密码，任何人都可以访问\n" +
                   "- **私密分享**：需要设置访问密码，只有知道密码的人才能访问\n" +
                   "- 可以设置链接有效期\n\n" +
                   "请妥善保管您的分享链接和密码。";
        } else if (lowerMessage.contains("备份") || lowerMessage.contains("backup")) {
            return "**关于文件备份**\n\n" +
                   "系统支持自动定时备份和手动备份。\n\n" +
                   "- **自动备份**：设置定时任务，系统自动执行\n" +
                   "- **手动备份**：随时触发备份操作\n\n" +
                   "您可以在备份页面创建备份任务，选择要备份的文件或文件夹。";
        } else if (lowerMessage.contains("同步") || lowerMessage.contains("sync")) {
            return "**关于文件同步**\n\n" +
                   "我们的网盘支持多设备文件同步，您可以在不同设备上访问相同的文件内容。\n\n" +
                   "- 确保网络连接正常\n" +
                   "- 文件会自动同步\n" +
                   "- 支持实时更新\n\n" +
                   "建议定期检查同步状态，确保重要文件已同步成功。";
        } else if (lowerMessage.contains("存储") || lowerMessage.contains("空间") || lowerMessage.contains("storage")) {
            return "**关于存储空间**\n\n" +
                   "每个用户都有独立的存储空间配额。\n\n" +
                   "- 在首页可以查看当前已用空间和剩余空间\n" +
                   "- 支持多种文件类型\n" +
                   "- 大文件占用的空间较多\n\n" +
                   "如需扩容，请联系客服或升级账户类型。";
        } else if (lowerMessage.contains("账户") || lowerMessage.contains("密码") || lowerMessage.contains("登录")) {
            return "**关于账户管理**\n\n" +
                   "您可以在设置页面修改密码、管理个人信息。\n\n" +
                   "- **修改密码**：定期更换密码，提高账户安全性\n" +
                   "- **个人信息**：随时更新您的个人资料\n" +
                   "- **安全建议**：不要与他人共享账户信息\n\n" +
                   "如忘记密码，请联系客服重置。";
        } else if (lowerMessage.contains("你好") || lowerMessage.contains("hello") || lowerMessage.contains("hi")) {
            return "您好！👋\n\n" +
                   "我是网盘系统的智能客服助手。我可以帮您解答以下问题：\n\n" +
                   "✓ 文件上传/下载\n" +
                   "✓ 文件分享\n" +
                   "✓ 文件备份\n" +
                   "✓ 文件同步\n" +
                   "✓ 存储空间管理\n" +
                   "✓ 账户安全设置\n\n" +
                   "请问有什么可以帮您的？";
        } else if (lowerMessage.contains("谢谢") || lowerMessage.contains("感谢")) {
            return "不客气！😊\n\n" +
                   "很高兴能帮到您。如果有其他问题，随时可以问我。";
        } else {
            return "感谢您的提问！🤔\n\n" +
                   "我已收到您的问题。目前系统正在演示模式，如需获得AI智能回答，请在配置文件中设置有效的OpenAI API Key。\n\n" +
                   "您也可以联系人工客服获取帮助。";
        }
    }

    private String getOrCreateSession(Long userId) {
        List<ChatMessage> messages = chatMessageRepository.findByUserIdOrderByTimestampAsc(userId);
        if (messages.isEmpty()) {
            return UUID.randomUUID().toString();
        }
        return messages.get(0).getSessionId();
    }

    public List<ChatMessageDTO> getChatHistory(Long userId, String sessionId) {
        List<ChatMessage> messages;
        if (sessionId != null && !sessionId.isEmpty()) {
            messages = chatMessageRepository.findByUserIdAndSessionIdOrderByTimestampAsc(userId, sessionId);
        } else {
            messages = chatMessageRepository.findByUserIdOrderByTimestampAsc(userId);
        }
        return messages.stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Transactional
    public void clearChatHistory(Long userId) {
        chatMessageRepository.deleteByUserId(userId);
    }

    @Transactional
    public void clearSessionHistory(Long userId, String sessionId) {
        chatMessageRepository.deleteBySessionId(sessionId);
    }

    /**
     * 发送消息接口（Flux流式）
     * 使用Flux返回流式响应，参考Spring AI的Flux实例
     */
    @Transactional
    public Flux<String> sendMessageStreamFlux(Long userId, String sessionId, String message) {
        String finalSessionId = sessionId != null ? sessionId : UUID.randomUUID().toString();

        // 保存用户消息
        ChatMessage userMsg = new ChatMessage();
        userMsg.setUserId(userId);
        userMsg.setSessionId(finalSessionId);
        userMsg.setRole("user");
        userMsg.setContent(message);
        chatMessageRepository.save(userMsg);

        // 构建上下文
        List<ChatMessage> history = chatMessageRepository
                .findByUserIdAndSessionIdOrderByTimestampAsc(userId, finalSessionId);

        List<Message> messages = new ArrayList<>();
        messages.add(new SystemMessage(SYSTEM_PROMPT));

        // 只取最近10条历史消息
        int startIndex = Math.max(0, history.size() - 10);
        for (int i = startIndex; i < history.size(); i++) {
            ChatMessage msg = history.get(i);
            if ("user".equals(msg.getRole())) {
                messages.add(new UserMessage(msg.getContent()));
            }
        }

        // 添加当前用户消息
        messages.add(new UserMessage(message));

        // 如果没有配置API Key，返回预设回复的Flux
        if (chatClient == null || apiKey == null || apiKey.isEmpty()) {
            String mockResponse = generateMockResponse(message);
            return Flux.just(mockResponse);
        }

        // 使用ChatClient的stream方法获取Flux
        // 将Spring AI的Flux<String>直接返回
        return chatClient.prompt()
                .messages(messages)
                .stream()
                .content()
                .doOnComplete(() -> {
                    // 流式响应完成后，保存完整的AI响应
                    // 注意：这里需要其他方式获取完整响应
                    log.info("流式响应完成");
                })
                .doOnError(error -> {
                    log.error("流式响应错误", error);
                })
                .map(chunk -> {
                    // 发送SSE格式的数据
                    return "data:" + chunk + "\n\n";
                });
    }

    private ChatMessageDTO toDTO(ChatMessage message) {
        ChatMessageDTO dto = new ChatMessageDTO();
        dto.setId(message.getId());
        dto.setUserId(message.getUserId());
        dto.setSessionId(message.getSessionId());
        dto.setRole(message.getRole());
        dto.setContent(message.getContent());
        dto.setTimestamp(message.getTimestamp());
        return dto;
    }
}
