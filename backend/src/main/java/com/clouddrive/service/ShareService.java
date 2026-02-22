package com.clouddrive.service;

import com.clouddrive.dto.ShareLinkDTO;
import com.clouddrive.entity.File;
import com.clouddrive.entity.ShareLink;
import com.clouddrive.repository.FileRepository;
import com.clouddrive.repository.ShareLinkRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ShareService {

    private final ShareLinkRepository shareLinkRepository;

    private final FileRepository fileRepository;

    private final PasswordEncoder passwordEncoder;

    @Transactional
    public ShareLinkDTO createShareLink(Long userId, Long fileId, String accessType,
                                         String password, String permissions,
                                         Integer maxAccessCount, LocalDateTime expiresAt,
                                         String title, String description) {

        File file = fileRepository.findByIdAndUserId(fileId, userId)
                .orElseThrow(() -> new RuntimeException("文件不存在"));

        ShareLink shareLink = new ShareLink();
        shareLink.setUserId(userId);
        shareLink.setFileId(fileId);
        shareLink.setLinkToken(UUID.randomUUID().toString().replace("-", ""));
        shareLink.setAccessType(accessType != null ? accessType : "public");

        if (password != null && !password.isEmpty()) {
            shareLink.setPassword(passwordEncoder.encode(password));
            shareLink.setAccessType("private");
        }

        shareLink.setPermissions(permissions != null ? permissions : "view,download");
        shareLink.setMaxAccessCount(maxAccessCount);
        shareLink.setExpiresAt(expiresAt);
        shareLink.setTitle(title != null ? title : file.getName());
        shareLink.setDescription(description);

        shareLink = shareLinkRepository.save(shareLink);

        return toDTO(shareLink, file);
    }

    public ShareLinkDTO getShareLinkByToken(String token) {
        ShareLink shareLink = shareLinkRepository.findByLinkToken(token)
                .orElseThrow(() -> new RuntimeException("分享链接不存在"));

        if (!shareLink.getIsActive()) {
            throw new RuntimeException("分享链接已失效");
        }

        if (shareLink.getExpiresAt() != null && shareLink.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("分享链接已过期");
        }

        if (shareLink.getMaxAccessCount() != null && shareLink.getAccessCount() >= shareLink.getMaxAccessCount()) {
            throw new RuntimeException("分享链接访问次数已达上限");
        }

        shareLink.setAccessCount(shareLink.getAccessCount() + 1);
        shareLinkRepository.save(shareLink);

        File file = fileRepository.findById(shareLink.getFileId())
                .orElseThrow(() -> new RuntimeException("文件不存在"));

        return toDTO(shareLink, file);
    }

    public boolean validatePassword(String token, String password) {
        ShareLink shareLink = shareLinkRepository.findByLinkToken(token)
                .orElseThrow(() -> new RuntimeException("分享链接不存在"));

        if (shareLink.getPassword() == null) {
            return true;
        }

        return passwordEncoder.matches(password, shareLink.getPassword());
    }

    public List<ShareLinkDTO> getUserShareLinks(Long userId) {
        List<ShareLink> shareLinks = shareLinkRepository.findByUserIdAndIsActiveTrue(userId);
        return shareLinks.stream()
                .map(link -> {
                    File file = fileRepository.findById(link.getFileId()).orElse(null);
                    return toDTO(link, file != null ? file : null);
                })
                .collect(Collectors.toList());
    }

    @Transactional
    public ShareLinkDTO updateShareLink(Long userId, Long shareId, String accessType,
                                          String password, String permissions,
                                          Integer maxAccessCount, LocalDateTime expiresAt,
                                          String title, String description) {

        ShareLink shareLink = shareLinkRepository.findById(shareId)
                .orElseThrow(() -> new RuntimeException("分享链接不存在"));

        if (!shareLink.getUserId().equals(userId)) {
            throw new RuntimeException("无权限修改此分享链接");
        }

        if (accessType != null) {
            shareLink.setAccessType(accessType);
        }

        if (password != null) {
            if (password.isEmpty()) {
                shareLink.setPassword(null);
            } else {
                shareLink.setPassword(passwordEncoder.encode(password));
            }
        }

        if (permissions != null) {
            shareLink.setPermissions(permissions);
        }

        shareLink.setMaxAccessCount(maxAccessCount);
        shareLink.setExpiresAt(expiresAt);

        if (title != null) {
            shareLink.setTitle(title);
        }

        if (description != null) {
            shareLink.setDescription(description);
        }

        shareLink = shareLinkRepository.save(shareLink);

        File file = fileRepository.findById(shareLink.getFileId()).orElse(null);
        return toDTO(shareLink, file);
    }

    @Transactional
    public void deleteShareLink(Long userId, Long shareId) {
        ShareLink shareLink = shareLinkRepository.findById(shareId)
                .orElseThrow(() -> new RuntimeException("分享链接不存在"));

        if (!shareLink.getUserId().equals(userId)) {
            throw new RuntimeException("无权限删除此分享链接");
        }

        shareLink.setIsActive(false);
        shareLinkRepository.save(shareLink);
    }

    private ShareLinkDTO toDTO(ShareLink shareLink, File file) {
        ShareLinkDTO dto = new ShareLinkDTO();
        dto.setId(shareLink.getId());
        dto.setUserId(shareLink.getUserId());
        dto.setFileId(shareLink.getFileId());
        dto.setLinkToken(shareLink.getLinkToken());
        dto.setAccessType(shareLink.getAccessType());
        dto.setPermissions(shareLink.getPermissions());
        dto.setMaxAccessCount(shareLink.getMaxAccessCount());
        dto.setAccessCount(shareLink.getAccessCount());
        dto.setExpiresAt(shareLink.getExpiresAt());
        dto.setTitle(shareLink.getTitle());
        dto.setDescription(shareLink.getDescription());
        dto.setIsActive(shareLink.getIsActive());
        dto.setCreatedAt(shareLink.getCreatedAt());
        dto.setFileName(file != null ? file.getName() : "未知文件");
        dto.setIsFolder(file != null ? file.getIsFolder() : false);
        dto.setShareUrl("/share/" + shareLink.getLinkToken());
        return dto;
    }
}
