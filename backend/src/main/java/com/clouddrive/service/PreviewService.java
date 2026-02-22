package com.clouddrive.service;

import com.clouddrive.entity.File;
import com.clouddrive.repository.FileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class PreviewService {

    private final FileRepository fileRepository;

    @Value("${file.storage.path}")
    private String storagePath;

    private static final Set<String> IMAGE_EXTENSIONS = Set.of(
            "jpg", "jpeg", "png", "gif", "bmp", "webp", "svg"
    );

    private static final Set<String> VIDEO_EXTENSIONS = Set.of(
            "mp4", "webm", "ogg", "mov", "avi", "mkv"
    );

    private static final Set<String> AUDIO_EXTENSIONS = Set.of(
            "mp3", "wav", "ogg", "flac", "aac", "m4a"
    );

    private static final Set<String> PDF_EXTENSIONS = Set.of("pdf");

    private static final Set<String> TEXT_EXTENSIONS = Set.of(
            "txt", "json", "xml", "html", "css", "js", "java", "py", "md", "log"
    );

    public byte[] getPreviewContent(Long userId, Long fileId) throws IOException {
        File file = fileRepository.findByIdAndUserId(fileId, userId)
                .orElseThrow(() -> new RuntimeException("文件不存在"));

        return Files.readAllBytes(Paths.get(file.getStoragePath()));
    }

    public String getPreviewType(Long fileId) {
        File file = fileRepository.findById(fileId).orElse(null);
        if (file == null || file.getExtension() == null) {
            return "unknown";
        }

        String ext = file.getExtension().toLowerCase();

        if (IMAGE_EXTENSIONS.contains(ext)) {
            return "image";
        } else if (VIDEO_EXTENSIONS.contains(ext)) {
            return "video";
        } else if (AUDIO_EXTENSIONS.contains(ext)) {
            return "audio";
        } else if (PDF_EXTENSIONS.contains(ext)) {
            return "pdf";
        } else if (TEXT_EXTENSIONS.contains(ext)) {
            return "text";
        }

        return "unknown";
    }

    public boolean isPreviewSupported(Long fileId) {
        String previewType = getPreviewType(fileId);
        return !previewType.equals("unknown");
    }

    public String getMimeType(Long fileId) {
        File file = fileRepository.findById(fileId).orElse(null);
        if (file == null || file.getMimeType() == null) {
            return "application/octet-stream";
        }
        return file.getMimeType();
    }

    public String getTextContent(Long userId, Long fileId) throws IOException {
        File file = fileRepository.findByIdAndUserId(fileId, userId)
                .orElseThrow(() -> new RuntimeException("文件不存在"));

        String extension = file.getExtension() != null ? file.getExtension().toLowerCase() : "";
        if (!TEXT_EXTENSIONS.contains(extension)) {
            throw new RuntimeException("不支持预览此文件类型");
        }

        Path path = Paths.get(file.getStoragePath());
        return Files.readString(path, StandardCharsets.UTF_8);
    }

    public byte[] getThumbnail(Long userId, Long fileId) throws IOException {
        File file = fileRepository.findByIdAndUserId(fileId, userId)
                .orElseThrow(() -> new RuntimeException("文件不存在"));

        if (!IMAGE_EXTENSIONS.contains(file.getExtension().toLowerCase())) {
            throw new RuntimeException("不支持生成此文件类型的缩略图");
        }

        return Files.readAllBytes(Paths.get(file.getStoragePath()));
    }
}
