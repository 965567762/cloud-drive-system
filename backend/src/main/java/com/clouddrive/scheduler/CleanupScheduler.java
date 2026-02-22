package com.clouddrive.scheduler;

import com.clouddrive.repository.FileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class CleanupScheduler {

    private final FileRepository fileRepository;

    /**
     * 每天凌晨2点执行，清理90天前删除的文件
     */
    @Scheduled(cron = "0 0 2 * * ?")
    @Transactional
    public void cleanupOldDeletedFiles() {
        log.info("开始清理90天前删除的文件...");

        LocalDateTime thresholdDate = LocalDateTime.now().minusDays(90);

        // 查询所有超过90天的已删除文件
        var oldDeletedFiles = fileRepository.findByIsDeletedTrueAndDeletedAtBefore(thresholdDate);

        log.info("找到 {} 个超过90天的已删除文件", oldDeletedFiles.size());

        int deletedCount = 0;
        int failedCount = 0;

        for (var file : oldDeletedFiles) {
            try {
                // 删除物理文件（如果不是文件夹）
                if (!file.getIsFolder() && file.getStoragePath() != null) {
                    Files.deleteIfExists(Paths.get(file.getStoragePath()));
                }

                // 从数据库中彻底删除
                fileRepository.delete(file);
                deletedCount++;
            } catch (IOException e) {
                log.error("删除文件失败: {} - {}", file.getName(), e.getMessage());
                failedCount++;
            }
        }

        log.info("清理完成：成功删除 {} 个文件，失败 {} 个文件", deletedCount, failedCount);
    }
}
