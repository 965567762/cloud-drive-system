package com.clouddrive.controller;

import com.clouddrive.security.JwtTokenProvider;
import com.clouddrive.service.PreviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/preview")
@RequiredArgsConstructor
public class PreviewController {

    private final PreviewService previewService;

    private final JwtTokenProvider jwtTokenProvider;

    /**
     * 文件预览接口
     * 获取文件的预览内容，支持图片、文本等格式，认证可选（分享文件可无需认证）
     */
    @GetMapping("/{fileId}")
    public ResponseEntity<?> previewFile(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Long fileId) throws IOException {

        String mimeType = previewService.getMimeType(fileId);

        byte[] content;
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            Long userId = getUserIdFromToken(authHeader);
            content = previewService.getPreviewContent(userId, fileId);
        } else {
            content = previewService.getPreviewContent(null, fileId);
        }

        MediaType mediaType = MediaType.parseMediaType(mimeType);

        // 如果是文本类型,添加UTF-8编码
        if (mimeType.startsWith("text/")) {
            mediaType = new MediaType("text", mediaType.getSubtype(), StandardCharsets.UTF_8);
        }

        return ResponseEntity.ok()
                .contentType(mediaType)
                .body(content);
    }

    /**
     * 获取文件预览类型接口
     * 返回文件的预览类型（image、text等）、MIME类型和是否支持预览
     */
    @GetMapping("/{fileId}/type")
    public ResponseEntity<Map<String, String>> getPreviewType(@PathVariable Long fileId) {
        String type = previewService.getPreviewType(fileId);
        String mimeType = previewService.getMimeType(fileId);
        boolean supported = previewService.isPreviewSupported(fileId);

        return ResponseEntity.ok(Map.of(
                "type", type,
                "mimeType", mimeType,
                "supported", String.valueOf(supported)
        ));
    }

    /**
     * 获取文本文件内容接口
     * 返回文本类型文件的内容，支持代码、文档等文本格式
     */
    @GetMapping("/{fileId}/text")
    public ResponseEntity<String> getTextContent(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long fileId) throws IOException {

        Long userId = getUserIdFromToken(authHeader);
        String content = previewService.getTextContent(userId, fileId);

        return ResponseEntity.ok()
                .contentType(new MediaType("text", "plain", StandardCharsets.UTF_8))
                .body(content);
    }

    /**
     * 获取图片缩略图接口
     * 返回图片文件的缩略图，用于快速预览
     */
    @GetMapping("/{fileId}/thumbnail")
    public ResponseEntity<byte[]> getThumbnail(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long fileId) throws IOException {

        Long userId = getUserIdFromToken(authHeader);
        byte[] thumbnail = previewService.getThumbnail(userId, fileId);

        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .body(thumbnail);
    }

    private Long getUserIdFromToken(String authHeader) {
        String token = authHeader.replace("Bearer ", "");
        return jwtTokenProvider.getUserIdFromToken(token);
    }
}
