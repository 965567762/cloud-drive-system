package com.clouddrive.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ChatMessageDTO {

    private Long id;

    private Long userId;

    private String sessionId;

    private String role;

    private String content;

    private LocalDateTime timestamp;
}
