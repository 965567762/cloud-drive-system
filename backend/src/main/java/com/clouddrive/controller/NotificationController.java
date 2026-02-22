package com.clouddrive.controller;

import com.clouddrive.dto.NotificationDTO;
import com.clouddrive.service.NotificationService;
import com.clouddrive.security.JwtTokenProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@CrossOrigin(origins = {
    "http://localhost:5173",
    "http://localhost:5174"
})
public class NotificationController {

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private Long getUserIdFromToken(String token) {
        try {
            return jwtTokenProvider.getUserIdFromToken(token);
        } catch (Exception e) {
            return null;
        }
    }

    @GetMapping
    public ResponseEntity<?> getNotifications(@RequestHeader(value = "Authorization", required = false) String token) {
        Long userId = getUserIdFromToken(token);
        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("error", "未授权"));
        }

        List<NotificationDTO> notifications = notificationService.getUserNotifications(userId);
        return ResponseEntity.ok(notifications);
    }

    @GetMapping("/unread")
    public ResponseEntity<?> getUnreadNotifications(@RequestHeader(value = "Authorization", required = false) String token) {
        Long userId = getUserIdFromToken(token);
        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("error", "未授权"));
        }

        List<NotificationDTO> notifications = notificationService.getUnreadNotifications(userId);
        return ResponseEntity.ok(notifications);
    }

    @GetMapping("/unread-count")
    public ResponseEntity<?> getUnreadCount(@RequestHeader(value = "Authorization", required = false) String token) {
        Long userId = getUserIdFromToken(token);
        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("error", "未授权"));
        }

        long count = notificationService.getUnreadCount(userId);
        return ResponseEntity.ok(Map.of("count", count));
    }

    @PostMapping("/{id}/read")
    public ResponseEntity<?> markAsRead(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String token) {
        Long userId = getUserIdFromToken(token);
        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("error", "未授权"));
        }

        notificationService.markAsRead(id);
        return ResponseEntity.ok(Map.of("message", "标记为已读"));
    }

    @PostMapping("/read-all")
    public ResponseEntity<?> markAllAsRead(@RequestHeader(value = "Authorization", required = false) String token) {
        Long userId = getUserIdFromToken(token);
        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("error", "未授权"));
        }

        notificationService.markAllAsRead(userId);
        return ResponseEntity.ok(Map.of("message", "全部标记为已读"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteNotification(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String token) {
        Long userId = getUserIdFromToken(token);
        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("error", "未授权"));
        }

        notificationService.deleteNotification(id);
        return ResponseEntity.ok(Map.of("message", "删除成功"));
    }

    @DeleteMapping
    public ResponseEntity<?> deleteAllNotifications(@RequestHeader(value = "Authorization", required = false) String token) {
        Long userId = getUserIdFromToken(token);
        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("error", "未授权"));
        }

        notificationService.deleteAllUserNotifications(userId);
        return ResponseEntity.ok(Map.of("message", "全部删除成功"));
    }

    @PostMapping("/create")
    public ResponseEntity<?> createNotification(@RequestBody Map<String, Object> request) {
        Long userId = request.containsKey("userId") ? Long.valueOf(request.get("userId").toString()) : null;
        if (userId == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "用户ID不能为空"));
        }

        String type = request.getOrDefault("type", "system").toString();
        String title = request.get("title").toString();
        String content = request.get("content").toString();
        String link = request.containsKey("link") ? request.get("link").toString() : null;

        var notification = notificationService.createNotification(userId, type, title, content, link);
        return ResponseEntity.ok(notification);
    }
}
