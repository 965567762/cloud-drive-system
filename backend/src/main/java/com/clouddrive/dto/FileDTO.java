package com.clouddrive.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class FileDTO {

    private Long id;

    private Long userId;

    private Long parentId;

    private String name;

    private String fileType;

    private Long fileSize;

    private String fileHash;

    private String storagePath;

    private String mimeType;

    private Boolean isFolder;

    private String extension;

    private String thumbnailPath;

    private String syncStatus;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
