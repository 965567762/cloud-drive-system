package com.clouddrive.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ShareLinkDTO {

    private Long id;

    private Long userId;

    private Long fileId;

    private String linkToken;

    private String accessType;

    private String permissions;

    private Integer maxAccessCount;

    private Integer accessCount;

    private LocalDateTime expiresAt;

    private String title;

    private String description;

    private Boolean isActive;

    private LocalDateTime createdAt;

    private String shareUrl;

    private String fileName;

    private Boolean isFolder;
}
