package com.clouddrive.service;

import com.clouddrive.dto.FileDTO;
import com.clouddrive.entity.File;
import com.clouddrive.entity.User;
import com.clouddrive.repository.FileRepository;
import lombok.RequiredArgsConstructor;
import org.apache.commons.io.FilenameUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
@RequiredArgsConstructor
public class FileService {

    private final FileRepository fileRepository;

    private final UserService userService;

    @Value("${file.storage.path}")
    private String storagePath;

    public List<FileDTO> getFiles(Long userId, Long parentId) {
        List<File> files = fileRepository.findByUserIdAndParentIdAndIsDeletedFalse(userId, parentId);
        return files.stream().map(this::toDTO).collect(Collectors.toList());
    }

    public List<FileDTO> getRootFiles(Long userId) {
        List<File> files = fileRepository.findByUserIdAndParentIdIsNullAndIsDeletedFalse(userId);
        return files.stream().map(this::toDTO).collect(Collectors.toList());
    }

    public FileDTO getFileById(Long userId, Long fileId) {
        File file = fileRepository.findByIdAndUserId(fileId, userId)
                .orElseThrow(() -> new RuntimeException("文件不存在"));
        return toDTO(file);
    }

    @Transactional
    public FileDTO uploadFile(Long userId, Long parentId, MultipartFile file) throws IOException {
        User user = userService.getUserById(userId);

        if (user.getStorageUsed() + file.getSize() > user.getStorageQuota()) {
            throw new RuntimeException("存储空间不足");
        }

        // 读取文件字节数组（在transferTo之前）
        byte[] fileBytes = file.getBytes();

        // 计算文件哈希
        String fileHash = calculateFileHash(fileBytes);

        // 生成唯一的文件名（支持重复上传）
        String originalName = file.getOriginalFilename();
        String uniqueName = generateUniqueFileName(userId, parentId, originalName);

        String extension = FilenameUtils.getExtension(originalName);
        String storedFileName = UUID.randomUUID().toString() + (extension.isEmpty() ? "" : "." + extension);

        Path storageDir = Paths.get(storagePath, userId.toString());

        // 将相对路径转换为绝对路径
        if (!storageDir.isAbsolute()) {
            String userDir = System.getProperty("user.dir");
            storageDir = Paths.get(userDir, storagePath, userId.toString());
        }

        Files.createDirectories(storageDir);

        Path filePath = storageDir.resolve(storedFileName);
        file.transferTo(filePath.toFile());

        File fileEntity = new File();
        fileEntity.setUserId(userId);
        fileEntity.setParentId(parentId);
        fileEntity.setName(uniqueName); // 使用唯一文件名
        fileEntity.setFileType(getFileType(extension));
        fileEntity.setFileSize(file.getSize());
        fileEntity.setFileHash(fileHash);
        fileEntity.setStoragePath(filePath.toString());
        fileEntity.setMimeType(file.getContentType());
        fileEntity.setExtension(extension);
        fileEntity.setIsFolder(false);
        fileEntity.setSyncStatus("synced");

        fileEntity = fileRepository.save(fileEntity);

        userService.updateStorageUsed(userId, file.getSize());

        return toDTO(fileEntity);
    }

    /**
     * 生成唯一的文件名，如果同名文件存在则添加(1)、(2)、(3)等序号
     */
    private String generateUniqueFileName(Long userId, Long parentId, String originalName) {
        List<File> existingFiles;

        if (parentId == null) {
            existingFiles = fileRepository.findByUserIdAndParentIdIsNullAndName(userId, originalName);
        } else {
            existingFiles = fileRepository.findByUserIdAndParentIdAndName(userId, parentId, originalName);
        }

        // 如果没有同名文件，直接返回原名
        if (existingFiles.isEmpty()) {
            return originalName;
        }

        // 分离文件名和扩展名
        String extension = FilenameUtils.getExtension(originalName);
        String baseName = FilenameUtils.removeExtension(originalName);

        // 查找最大的序号
        int maxIndex = 0;
        for (File existingFile : existingFiles) {
            String existingName = existingFile.getName();
            String existingBaseName = FilenameUtils.removeExtension(existingName);
            
            // 检查是否已经是带序号的文件名
            if (existingBaseName.startsWith(baseName)) {
                String suffix = existingBaseName.substring(baseName.length());
                if (suffix.matches("\\(\\d+\\)")) {
                    // 提取序号
                    String indexStr = suffix.substring(1, suffix.length() - 1);
                    try {
                        int index = Integer.parseInt(indexStr);
                        maxIndex = Math.max(maxIndex, index);
                    } catch (NumberFormatException e) {
                        // 忽略格式错误的序号
                    }
                }
            }
        }

        // 生成新的带序号的文件名
        int newIndex = maxIndex + 1;
        String newBaseName = baseName + "(" + newIndex + ")";
        return extension.isEmpty() ? newBaseName : newBaseName + "." + extension;
    }

    @Transactional
    public FileDTO createFolder(Long userId, Long parentId, String name) {
        // 生成唯一的文件夹名
        String uniqueName = generateUniqueFileName(userId, parentId, name);

        File folder = new File();
        folder.setUserId(userId);
        folder.setParentId(parentId);
        folder.setName(uniqueName); // 使用唯一文件夹名
        folder.setIsFolder(true);
        folder.setFileType("folder");
        folder.setSyncStatus("synced");

        folder = fileRepository.save(folder);
        return toDTO(folder);
    }

    @Transactional
    public FileDTO updateFile(Long userId, Long fileId, String newName) {
        File file = fileRepository.findByIdAndUserId(fileId, userId)
                .orElseThrow(() -> new RuntimeException("文件不存在"));

        file.setName(newName);
        file = fileRepository.save(file);
        return toDTO(file);
    }

    @Transactional
    public void deleteFile(Long userId, Long fileId) {
        File file = fileRepository.findByIdAndUserId(fileId, userId)
                .orElseThrow(() -> new RuntimeException("文件不存在"));

        // 软删除：设置为删除状态并记录删除时间
        softDeleteFileRecursive(userId, fileId, LocalDateTime.now());
    }

    @Transactional
    private void softDeleteFileRecursive(Long userId, Long fileId, LocalDateTime deletedAt) {
        File file = fileRepository.findByIdAndUserId(fileId, userId)
                .orElseThrow(() -> new RuntimeException("文件不存在"));

        // 标记为已删除
        file.setIsDeleted(true);
        file.setDeletedAt(deletedAt);
        fileRepository.save(file);

        // 如果是文件夹，递归删除所有子文件和子文件夹
        if (file.getIsFolder()) {
            List<File> children = fileRepository.findByUserIdAndParentIdAndIsDeletedFalse(userId, fileId);
            for (File child : children) {
                softDeleteFileRecursive(userId, child.getId(), deletedAt);
            }
        }
    }

    public List<FileDTO> getDeletedFiles(Long userId) {
        List<File> files = fileRepository.findByUserIdAndIsDeletedTrue(userId);
        return files.stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Transactional
    public void restoreFile(Long userId, Long fileId) {
        restoreFileRecursive(userId, fileId);
    }

    @Transactional
    private void restoreFileRecursive(Long userId, Long fileId) {
        File file = fileRepository.findByIdAndUserId(fileId, userId)
                .orElseThrow(() -> new RuntimeException("文件不存在"));

        if (!file.getIsDeleted()) {
            return; // 文件未被删除，无需恢复
        }

        // 恢复文件/文件夹
        file.setIsDeleted(false);
        file.setDeletedAt(null);
        fileRepository.save(file);

        // 如果是文件夹，递归恢复所有子文件和子文件夹
        if (file.getIsFolder()) {
            List<File> children = fileRepository.findByUserIdAndParentIdAndIsDeletedTrue(userId, fileId);
            for (File child : children) {
                restoreFileRecursive(userId, child.getId());
            }
        }
    }

    @Transactional
    public void permanentlyDeleteFile(Long userId, Long fileId) {
        permanentlyDeleteFileRecursive(userId, fileId);
    }

    @Transactional
    private void permanentlyDeleteFileRecursive(Long userId, Long fileId) {
        File file = fileRepository.findByIdAndUserId(fileId, userId)
                .orElseThrow(() -> new RuntimeException("文件不存在"));

        // 如果是文件夹，先递归删除所有子文件和子文件夹
        if (file.getIsFolder()) {
            List<File> children = fileRepository.findByUserIdAndParentIdAndIsDeletedTrue(userId, fileId);
            for (File child : children) {
                permanentlyDeleteFileRecursive(userId, child.getId());
            }
        }

        // 删除物理文件（如果不是文件夹）
        if (!file.getIsFolder() && file.getStoragePath() != null) {
            try {
                Files.deleteIfExists(Paths.get(file.getStoragePath()));
            } catch (IOException e) {
                System.err.println("删除物理文件失败: " + e.getMessage());
            }
            // 扣除已使用存储空间
            userService.reduceStorageUsed(userId, file.getFileSize());
        }

        // 从数据库中彻底删除
        fileRepository.delete(file);
    }

    @Transactional
    public void moveFile(Long userId, Long fileId, Long newParentId) {
        File file = fileRepository.findByIdAndUserId(fileId, userId)
                .orElseThrow(() -> new RuntimeException("文件不存在"));

        file.setParentId(newParentId);
        fileRepository.save(file);
    }

    public byte[] downloadFile(Long userId, Long fileId) throws IOException {
        File file = fileRepository.findByIdAndUserId(fileId, userId)
                .orElseThrow(() -> new RuntimeException("文件不存在"));

        if (file.getIsFolder()) {
            return downloadFolderAsZip(userId, fileId, file.getName());
        } else {
            return Files.readAllBytes(Paths.get(file.getStoragePath()));
        }
    }

    public byte[] downloadFolderAsZip(Long userId, Long folderId, String folderName) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            zipFolder(userId, folderId, folderName, zos);
        }
        return baos.toByteArray();
    }

    private void zipFolder(Long userId, Long folderId, String currentPath, ZipOutputStream zos) throws IOException {
        List<File> files = fileRepository.findByUserIdAndParentIdAndIsDeletedFalse(userId, folderId);

        // 如果文件夹为空，创建一个空的目录条目
        if (files.isEmpty()) {
            ZipEntry zipEntry = new ZipEntry(currentPath + "/");
            zos.putNextEntry(zipEntry);
            zos.closeEntry();
            return;
        }

        for (File file : files) {
            String entryName = currentPath + "/" + file.getName();

            if (file.getIsFolder()) {
                // 创建文件夹条目
                ZipEntry folderEntry = new ZipEntry(entryName + "/");
                zos.putNextEntry(folderEntry);
                zos.closeEntry();
                // 递归处理子文件夹，传入子文件夹的完整路径
                zipFolder(userId, file.getId(), entryName, zos);
            } else {
                ZipEntry zipEntry = new ZipEntry(entryName);
                zos.putNextEntry(zipEntry);

                Path filePath = Paths.get(file.getStoragePath());
                Files.copy(filePath, zos);

                zos.closeEntry();
            }
        }
    }

    public List<FileDTO> searchFiles(Long userId, String keyword) {
        List<File> files = fileRepository.searchFiles(userId, keyword);
        return files.stream().map(this::toDTO).collect(Collectors.toList());
    }

    private String calculateFileHash(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(bytes);
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("计算文件哈希失败", e);
        }
    }

    private String getFileType(String extension) {
        if (extension == null || extension.isEmpty()) return "other";

        extension = extension.toLowerCase();

        if (List.of("jpg", "jpeg", "png", "gif", "bmp", "webp", "svg").contains(extension)) {
            return "image";
        } else if (List.of("mp4", "avi", "mkv", "mov", "wmv", "flv").contains(extension)) {
            return "video";
        } else if (List.of("mp3", "wav", "flac", "aac", "ogg", "wma").contains(extension)) {
            return "audio";
        } else if (List.of("doc", "docx", "pdf", "txt", "xls", "xlsx", "ppt", "pptx").contains(extension)) {
            return "document";
        } else if (List.of("zip", "rar", "7z", "tar", "gz").contains(extension)) {
            return "archive";
        } else {
            return "other";
        }
    }

    private FileDTO toDTO(File file) {
        FileDTO dto = new FileDTO();
        dto.setId(file.getId());
        dto.setUserId(file.getUserId());
        dto.setParentId(file.getParentId());
        dto.setName(file.getName());
        dto.setFileType(file.getFileType());
        dto.setFileSize(file.getFileSize());
        dto.setFileHash(file.getFileHash());
        dto.setStoragePath(file.getStoragePath());
        dto.setMimeType(file.getMimeType());
        dto.setIsFolder(file.getIsFolder());
        dto.setExtension(file.getExtension());
        dto.setThumbnailPath(file.getThumbnailPath());
        dto.setSyncStatus(file.getSyncStatus());
        dto.setCreatedAt(file.getCreatedAt());
        dto.setUpdatedAt(file.getUpdatedAt());
        return dto;
    }

    private void logError(String message, Exception e) {
        System.err.println(message + ": " + e.getMessage());
    }
}
