package com.clouddrive.controller;

import com.clouddrive.dto.ShareLinkDTO;
import com.clouddrive.entity.File;
import com.clouddrive.repository.FileRepository;
import com.clouddrive.security.JwtTokenProvider;
import com.clouddrive.service.FileService;
import com.clouddrive.service.ShareService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/share")
@RequiredArgsConstructor
public class ShareController {

    private final ShareService shareService;

    private final JwtTokenProvider jwtTokenProvider;

    private final FileService fileService;

    private final FileRepository fileRepository;

    /**
     * 创建分享链接接口
     * 为指定文件或文件夹创建分享链接，可设置访问类型、密码、权限、有效期等
     */
    @PostMapping("/create")
    public ResponseEntity<ShareLinkDTO> createShareLink(
            @RequestHeader("Authorization") String authHeader,
            @RequestBody Map<String, Object> request) {

        Long userId = getUserIdFromToken(authHeader);
        Long fileId = Long.parseLong(request.get("fileId").toString());

        String accessType = (String) request.getOrDefault("accessType", "public");
        String password = (String) request.get("password");
        String permissions = (String) request.getOrDefault("permissions", "view,download");
        Integer maxAccessCount = request.get("maxAccessCount") != null ?
                Integer.parseInt(request.get("maxAccessCount").toString()) : null;
        LocalDateTime expiresAt = request.get("expiresAt") != null ?
                LocalDateTime.parse(request.get("expiresAt").toString()) : null;
        String title = (String) request.get("title");
        String description = (String) request.get("description");

        ShareLinkDTO shareLink = shareService.createShareLink(
                userId, fileId, accessType, password, permissions,
                maxAccessCount, expiresAt, title, description
        );

        return ResponseEntity.ok(shareLink);
    }

    /**
     * 获取分享链接信息接口
     * 根据分享令牌返回分享链接的详细信息，无需登录
     */
    @GetMapping("/{token}")
    public ResponseEntity<ShareLinkDTO> getShareLink(@PathVariable String token) {
        ShareLinkDTO shareLink = shareService.getShareLinkByToken(token);
        return ResponseEntity.ok(shareLink);
    }

    /**
     * 下载分享的文件接口
     * 通过分享链接下载文件或文件夹（文件夹打包为ZIP），支持中文文件名，无需登录
     */
    @GetMapping("/{token}/download")
    public ResponseEntity<byte[]> downloadSharedFile(@PathVariable String token) throws IOException {
        ShareLinkDTO shareLink = shareService.getShareLinkByToken(token);

        byte[] fileContent;
        String fileName;
        String contentType;

        if (shareLink.getIsFolder()) {
            // 文件夹：下载为 ZIP
            File folder = fileRepository.findById(shareLink.getFileId())
                    .orElseThrow(() -> new RuntimeException("文件不存在"));
            fileContent = fileService.downloadFolderAsZip(shareLink.getUserId(), shareLink.getFileId(), folder.getName());
            fileName = folder.getName() + ".zip";
            contentType = "application/zip";
        } else {
            // 文件：直接读取文件
            File file = fileRepository.findById(shareLink.getFileId())
                    .orElseThrow(() -> new RuntimeException("文件不存在"));
            fileContent = java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(file.getStoragePath()));
            fileName = file.getName();
            contentType = file.getMimeType() != null ? file.getMimeType() : "application/octet-stream";
        }

        // 对中文文件名进行 URL 编码
        String encodedFileName = java.net.URLEncoder.encode(fileName, "UTF-8");
        String contentDisposition = String.format("attachment; filename=\"%s\"; filename*=UTF-8''%s", fileName, encodedFileName);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition)
                .contentType(MediaType.parseMediaType(contentType))
                .body(fileContent);
    }

    /**
     * 验证分享链接密码接口
     * 验证密码保护型分享链接的访问密码
     */
    @PostMapping("/{token}/access")
    public ResponseEntity<Map<String, Object>> accessShareLink(
            @PathVariable String token,
            @RequestBody Map<String, String> request) {

        String password = request.get("password");
        boolean valid = shareService.validatePassword(token, password);

        if (!valid) {
            return ResponseEntity.badRequest().body(Map.of("error", "密码错误"));
        }

        ShareLinkDTO shareLink = shareService.getShareLinkByToken(token);
        return ResponseEntity.ok(Map.of(
                "valid", true,
                "shareLink", shareLink
        ));
    }

    /**
     * 获取我的分享列表接口
     * 返回当前用户创建的所有分享链接
     */
    @GetMapping("/my")
    public ResponseEntity<List<ShareLinkDTO>> getMyShareLinks(
            @RequestHeader("Authorization") String authHeader) {

        Long userId = getUserIdFromToken(authHeader);
        List<ShareLinkDTO> shareLinks = shareService.getUserShareLinks(userId);
        return ResponseEntity.ok(shareLinks);
    }

    /**
     * 更新分享链接接口
     * 修改分享链接的配置信息（访问类型、密码、权限、有效期等）
     */
    @PutMapping("/{shareId}")
    public ResponseEntity<ShareLinkDTO> updateShareLink(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long shareId,
            @RequestBody Map<String, Object> request) {

        Long userId = getUserIdFromToken(authHeader);

        String accessType = (String) request.get("accessType");
        String password = (String) request.get("password");
        String permissions = (String) request.get("permissions");
        Integer maxAccessCount = request.get("maxAccessCount") != null ?
                Integer.parseInt(request.get("maxAccessCount").toString()) : null;
        LocalDateTime expiresAt = request.get("expiresAt") != null ?
                LocalDateTime.parse(request.get("expiresAt").toString()) : null;
        String title = (String) request.get("title");
        String description = (String) request.get("description");

        ShareLinkDTO shareLink = shareService.updateShareLink(
                userId, shareId, accessType, password, permissions,
                maxAccessCount, expiresAt, title, description
        );

        return ResponseEntity.ok(shareLink);
    }

    /**
     * 取消分享接口
     * 删除指定的分享链接，使其失效
     */
    @DeleteMapping("/{shareId}")
    public ResponseEntity<Void> deleteShareLink(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long shareId) {

        Long userId = getUserIdFromToken(authHeader);
        shareService.deleteShareLink(userId, shareId);
        return ResponseEntity.noContent().build();
    }

    private Long getUserIdFromToken(String authHeader) {
        String token = authHeader.replace("Bearer ", "");
        return jwtTokenProvider.getUserIdFromToken(token);
    }
}

