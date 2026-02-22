package com.clouddrive.controller;

import com.clouddrive.dto.FileDTO;
import com.clouddrive.security.JwtTokenProvider;
import com.clouddrive.service.FileService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/files")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    private final JwtTokenProvider jwtTokenProvider;

    /**
     * 获取文件列表接口
     * 根据父文件夹ID获取当前用户下的文件列表，如果不传parentId则返回根目录文件
     */
    @GetMapping
    public ResponseEntity<List<FileDTO>> getFiles(
            @RequestHeader("Authorization") String authHeader,
            @RequestParam(required = false) Long parentId) {

        Long userId = getUserIdFromToken(authHeader);
        List<FileDTO> files;

        if (parentId == null) {
            files = fileService.getRootFiles(userId);
        } else {
            files = fileService.getFiles(userId, parentId);
        }

        return ResponseEntity.ok(files);
    }

    /**
     * 获取单个文件信息接口
     * 根据文件ID返回文件的详细信息
     */
    @GetMapping("/{fileId}")
    public ResponseEntity<FileDTO> getFile(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long fileId) {

        Long userId = getUserIdFromToken(authHeader);
        FileDTO file = fileService.getFileById(userId, fileId);
        return ResponseEntity.ok(file);
    }

    /**
     * 上传文件接口
     * 将文件上传到指定目录，如果不指定parentId则上传到根目录
     */
    @PostMapping("/upload")
    public ResponseEntity<FileDTO> uploadFile(
            @RequestHeader("Authorization") String authHeader,
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) Long parentId) throws IOException {

        Long userId = getUserIdFromToken(authHeader);
        FileDTO uploadedFile = fileService.uploadFile(userId, parentId, file);
        return ResponseEntity.ok(uploadedFile);
    }

    /**
     * 创建文件夹接口
     * 在指定目录下创建新文件夹
     */
    @PostMapping("/folder")
    public ResponseEntity<FileDTO> createFolder(
            @RequestHeader("Authorization") String authHeader,
            @RequestBody Map<String, Object> request) {

        Long userId = getUserIdFromToken(authHeader);
        Long parentId = request.get("parentId") != null ? Long.parseLong(request.get("parentId").toString()) : null;
        String name = request.get("name").toString();

        FileDTO folder = fileService.createFolder(userId, parentId, name);
        return ResponseEntity.ok(folder);
    }

    /**
     * 重命名文件/文件夹接口
     * 修改文件或文件夹的名称
     */
    @PutMapping("/{fileId}")
    public ResponseEntity<FileDTO> updateFile(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long fileId,
            @RequestBody Map<String, String> request) {

        Long userId = getUserIdFromToken(authHeader);
        String newName = request.get("name");
        FileDTO updatedFile = fileService.updateFile(userId, fileId, newName);
        return ResponseEntity.ok(updatedFile);
    }

    /**
     * 删除文件/文件夹接口（软删除）
     * 将文件移入回收站，支持90天自动清理
     */
    @DeleteMapping("/{fileId}")
    public ResponseEntity<Void> deleteFile(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long fileId) {

        Long userId = getUserIdFromToken(authHeader);
        fileService.deleteFile(userId, fileId);
        return ResponseEntity.noContent().build();
    }

    /**
     * 移动文件/文件夹接口
     * 将文件或文件夹移动到新的父目录
     */
    @PutMapping("/{fileId}/move")
    public ResponseEntity<Void> moveFile(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long fileId,
            @RequestBody Map<String, Long> request) {

        Long userId = getUserIdFromToken(authHeader);
        Long newParentId = request.get("parentId");
        fileService.moveFile(userId, fileId, newParentId);
        return ResponseEntity.ok().build();
    }

    /**
     * 下载文件接口
     * 下载文件或文件夹（文件夹打包为ZIP），支持中文文件名编码
     */
    @GetMapping("/{fileId}/download")
    public ResponseEntity<byte[]> downloadFile(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long fileId) throws IOException {

        Long userId = getUserIdFromToken(authHeader);
        byte[] fileContent = fileService.downloadFile(userId, fileId);

        FileDTO file = fileService.getFileById(userId, fileId);

        String contentType;
        String fileName;

        if (file.getIsFolder()) {
            contentType = "application/zip";
            fileName = file.getName() + ".zip";
        } else {
            contentType = file.getMimeType() != null ? file.getMimeType() : "application/octet-stream";
            fileName = file.getName();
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
     * 搜索文件接口
     * 根据关键词搜索用户的文件，支持按文件名和文件类型搜索
     */
    @GetMapping("/search")
    public ResponseEntity<List<FileDTO>> searchFiles(
            @RequestHeader("Authorization") String authHeader,
            @RequestParam String keyword) {

        Long userId = getUserIdFromToken(authHeader);
        List<FileDTO> files = fileService.searchFiles(userId, keyword);
        return ResponseEntity.ok(files);
    }

    /**
     * 获取回收站文件列表接口
     * 返回当前用户回收站中的所有已删除文件
     */
    @GetMapping("/trash")
    public ResponseEntity<List<FileDTO>> getTrash(
            @RequestHeader("Authorization") String authHeader) {

        Long userId = getUserIdFromToken(authHeader);
        List<FileDTO> files = fileService.getDeletedFiles(userId);
        return ResponseEntity.ok(files);
    }

    /**
     * 恢复文件接口
     * 将回收站中的文件恢复到原位置
     */
    @PostMapping("/{fileId}/restore")
    public ResponseEntity<Void> restoreFile(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long fileId) {

        Long userId = getUserIdFromToken(authHeader);
        fileService.restoreFile(userId, fileId);
        return ResponseEntity.ok().build();
    }

    /**
     * 永久删除文件接口
     * 彻底删除文件，不可恢复
     */
    @DeleteMapping("/{fileId}/permanent")
    public ResponseEntity<Void> permanentlyDeleteFile(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long fileId) {

        Long userId = getUserIdFromToken(authHeader);
        fileService.permanentlyDeleteFile(userId, fileId);
        return ResponseEntity.noContent().build();
    }

    private Long getUserIdFromToken(String authHeader) {
        String token = authHeader.replace("Bearer ", "");
        return jwtTokenProvider.getUserIdFromToken(token);
    }
}
