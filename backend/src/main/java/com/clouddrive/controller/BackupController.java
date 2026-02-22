package com.clouddrive.controller;

import com.clouddrive.entity.BackupTask;
import com.clouddrive.security.JwtTokenProvider;
import com.clouddrive.service.BackupService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/backup")
@RequiredArgsConstructor
public class BackupController {

    private final BackupService backupService;

    private final JwtTokenProvider jwtTokenProvider;

    /**
     * 创建备份任务接口
     * 创建新的备份任务，设置备份源、目标目录、定时计划等配置
     */
    @PostMapping("/config")
    public ResponseEntity<BackupTask> createBackupTask(
            @RequestHeader("Authorization") String authHeader,
            @RequestBody Map<String, Object> request) {

        Long userId = getUserIdFromToken(authHeader);

        String sourceDevice = (String) request.get("sourceDevice");
        String sourcePath = (String) request.get("sourcePath");
        Long targetFolderId = request.get("targetFolderId") != null ?
                Long.parseLong(request.get("targetFolderId").toString()) : null;
        String schedule = (String) request.getOrDefault("schedule", "0 0 2 * * ?");
        String backupType = (String) request.getOrDefault("backupType", "incremental");
        String fileTypes = (String) request.get("fileTypes");
        Boolean autoBackup = request.get("autoBackup") != null ?
                Boolean.parseBoolean(request.get("autoBackup").toString()) : true;
        Boolean wifiOnly = request.get("wifiOnly") != null ?
                Boolean.parseBoolean(request.get("wifiOnly").toString()) : true;

        BackupTask task = backupService.createBackupTask(
                userId, sourceDevice, sourcePath, targetFolderId,
                schedule, backupType, fileTypes, autoBackup, wifiOnly
        );

        return ResponseEntity.ok(task);
    }

    /**
     * 获取备份任务列表接口
     * 返回当前用户的所有备份任务
     */
    @GetMapping("/tasks")
    public ResponseEntity<List<BackupTask>> getBackupTasks(
            @RequestHeader("Authorization") String authHeader) {

        Long userId = getUserIdFromToken(authHeader);
        List<BackupTask> tasks = backupService.getUserBackupTasks(userId);
        return ResponseEntity.ok(tasks);
    }

    /**
     * 获取备份任务详情接口
     * 根据任务ID返回备份任务的详细信息
     */
    @GetMapping("/tasks/{taskId}")
    public ResponseEntity<BackupTask> getBackupTask(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long taskId) {

        Long userId = getUserIdFromToken(authHeader);
        BackupTask task = backupService.getBackupTaskById(userId, taskId);
        return ResponseEntity.ok(task);
    }

    /**
     * 更新备份任务接口
     * 修改备份任务的配置信息（定时计划、备份类型等）
     */
    @PutMapping("/tasks/{taskId}")
    public ResponseEntity<BackupTask> updateBackupTask(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long taskId,
            @RequestBody Map<String, Object> request) {

        Long userId = getUserIdFromToken(authHeader);

        String schedule = (String) request.get("schedule");
        String backupType = (String) request.get("backupType");
        String fileTypes = (String) request.get("fileTypes");
        Boolean autoBackup = request.get("autoBackup") != null ?
                Boolean.parseBoolean(request.get("autoBackup").toString()) : null;
        Boolean wifiOnly = request.get("wifiOnly") != null ?
                Boolean.parseBoolean(request.get("wifiOnly").toString()) : null;
        String status = (String) request.get("status");

        BackupTask task = backupService.updateBackupTask(
                userId, taskId, schedule, backupType, fileTypes, autoBackup, wifiOnly, status
        );

        return ResponseEntity.ok(task);
    }

    /**
     * 删除备份任务接口
     * 删除指定的备份任务
     */
    @DeleteMapping("/tasks/{taskId}")
    public ResponseEntity<Void> deleteBackupTask(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long taskId) {

        Long userId = getUserIdFromToken(authHeader);
        backupService.deleteBackupTask(userId, taskId);
        return ResponseEntity.noContent().build();
    }

    /**
     * 手动触发备份接口
     * 立即执行备份任务
     */
    @PostMapping("/trigger/{taskId}")
    public ResponseEntity<Map<String, String>> triggerBackup(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long taskId) {

        Long userId = getUserIdFromToken(authHeader);
        backupService.triggerBackup(userId, taskId);
        return ResponseEntity.ok(Map.of("message", "备份任务已触发"));
    }

    /**
     * 暂停备份任务接口
     * 暂停指定的备份任务
     */
    @PostMapping("/pause/{taskId}")
    public ResponseEntity<Void> pauseBackupTask(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long taskId) {

        Long userId = getUserIdFromToken(authHeader);
        backupService.pauseBackupTask(userId, taskId);
        return ResponseEntity.ok().build();
    }

    /**
     * 恢复备份任务接口
     * 恢复已暂停的备份任务
     */
    @PostMapping("/resume/{taskId}")
    public ResponseEntity<Void> resumeBackupTask(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long taskId) {

        Long userId = getUserIdFromToken(authHeader);
        backupService.resumeBackupTask(userId, taskId);
        return ResponseEntity.ok().build();
    }

    private Long getUserIdFromToken(String authHeader) {
        String token = authHeader.replace("Bearer ", "");
        return jwtTokenProvider.getUserIdFromToken(token);
    }
}
