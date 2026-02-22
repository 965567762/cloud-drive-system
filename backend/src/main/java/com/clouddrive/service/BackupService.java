package com.clouddrive.service;

import com.clouddrive.entity.BackupTask;
import com.clouddrive.entity.File;
import com.clouddrive.repository.BackupTaskRepository;
import com.clouddrive.repository.FileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BackupService {

    private final BackupTaskRepository backupTaskRepository;

    private final FileRepository fileRepository;

    private final FileService fileService;

    @Transactional
    public BackupTask createBackupTask(Long userId, String sourceDevice, String sourcePath,
                                        Long targetFolderId, String schedule,
                                        String backupType, String fileTypes,
                                        Boolean autoBackup, Boolean wifiOnly) {

        BackupTask task = new BackupTask();
        task.setUserId(userId);
        task.setSourceDevice(sourceDevice);
        task.setSourcePath(sourcePath);
        task.setTargetFolderId(targetFolderId);
        task.setSchedule(schedule);
        task.setBackupType(backupType != null ? backupType : "incremental");
        task.setFileTypes(fileTypes);
        task.setAutoBackup(autoBackup != null ? autoBackup : true);
        task.setWifiOnly(wifiOnly != null ? wifiOnly : true);
        task.setStatus("active");

        return backupTaskRepository.save(task);
    }

    public List<BackupTask> getUserBackupTasks(Long userId) {
        return backupTaskRepository.findByUserId(userId);
    }

    public BackupTask getBackupTaskById(Long userId, Long taskId) {
        return backupTaskRepository.findById(taskId)
                .filter(task -> task.getUserId().equals(userId))
                .orElseThrow(() -> new RuntimeException("备份任务不存在"));
    }

    @Transactional
    public BackupTask updateBackupTask(Long userId, Long taskId, String schedule,
                                        String backupType, String fileTypes,
                                        Boolean autoBackup, Boolean wifiOnly, String status) {

        BackupTask task = getBackupTaskById(userId, taskId);

        if (schedule != null) {
            task.setSchedule(schedule);
        }

        if (backupType != null) {
            task.setBackupType(backupType);
        }

        if (fileTypes != null) {
            task.setFileTypes(fileTypes);
        }

        if (autoBackup != null) {
            task.setAutoBackup(autoBackup);
        }

        if (wifiOnly != null) {
            task.setWifiOnly(wifiOnly);
        }

        if (status != null) {
            task.setStatus(status);
        }

        return backupTaskRepository.save(task);
    }

    @Transactional
    public void deleteBackupTask(Long userId, Long taskId) {
        BackupTask task = getBackupTaskById(userId, taskId);
        backupTaskRepository.delete(task);
    }

    @Transactional
    public void triggerBackup(Long userId, Long taskId) {
        BackupTask task = getBackupTaskById(userId, taskId);

        try {
            task.setStatus("running");
            backupTaskRepository.save(task);

            List<File> filesToBackup = fileRepository.findByUserIdAndIsDeletedFalse(userId);

            if (task.getFileTypes() != null && !task.getFileTypes().isEmpty()) {
                String[] types = task.getFileTypes().split(",");
                filesToBackup = filesToBackup.stream()
                        .filter(f -> {
                            if (f.getIsFolder()) return false;
                            for (String type : types) {
                                if (f.getFileType() != null && f.getFileType().equalsIgnoreCase(type.trim())) {
                                    return true;
                                }
                            }
                            return false;
                        })
                        .toList();
            }

            int totalFiles = filesToBackup.size();
            long totalSize = filesToBackup.stream()
                    .mapToLong(f -> f.getFileSize() != null ? f.getFileSize() : 0L)
                    .sum();

            task.setTotalFiles(totalFiles);
            task.setTotalSize(totalSize);
            task.setLastBackupAt(LocalDateTime.now());
            task.setStatus("active");
            task.setErrorMessage(null);

        } catch (Exception e) {
            task.setStatus("failed");
            task.setErrorMessage(e.getMessage());
        }

        backupTaskRepository.save(task);
    }

    @Scheduled(cron = "0 0 2 * * ?")
    public void scheduledBackup() {
        List<BackupTask> activeTasks = backupTaskRepository.findByStatusAndAutoBackupTrue("active");

        for (BackupTask task : activeTasks) {
            try {
                triggerBackup(task.getUserId(), task.getId());
            } catch (Exception e) {
                System.err.println("自动备份任务执行失败: " + e.getMessage());
            }
        }
    }

    public void pauseBackupTask(Long userId, Long taskId) {
        BackupTask task = getBackupTaskById(userId, taskId);
        task.setStatus("paused");
        backupTaskRepository.save(task);
    }

    public void resumeBackupTask(Long userId, Long taskId) {
        BackupTask task = getBackupTaskById(userId, taskId);
        task.setStatus("active");
        backupTaskRepository.save(task);
    }
}
