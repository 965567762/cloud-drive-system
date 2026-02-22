package com.clouddrive.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "backup_tasks")
public class BackupTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "source_device")
    private String sourceDevice; // phone, tablet, computer

    @Column(name = "source_path")
    private String sourcePath;

    @Column(name = "target_folder_id")
    private Long targetFolderId;

    @Column(name = "schedule")
    private String schedule; // cron expression

    @Column(name = "status")
    private String status = "active"; // active, paused, completed, failed

    @Column(name = "backup_type")
    private String backupType = "incremental"; // full, incremental

    @Column(name = "file_types")
    private String fileTypes; // comma-separated: photo,video,document

    @Column(name = "auto_backup")
    private Boolean autoBackup = true;

    @Column(name = "wifi_only")
    private Boolean wifiOnly = true;

    @Column(name = "last_backup_at")
    private LocalDateTime lastBackupAt;

    @Column(name = "next_backup_at")
    private LocalDateTime nextBackupAt;

    @Column(name = "total_files")
    private Integer totalFiles = 0;

    @Column(name = "total_size")
    private Long totalSize = 0L;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
