package com.clouddrive.repository;

import com.clouddrive.entity.BackupTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BackupTaskRepository extends JpaRepository<BackupTask, Long> {

    List<BackupTask> findByUserId(Long userId);

    List<BackupTask> findByUserIdAndStatus(Long userId, String status);

    List<BackupTask> findByStatusAndAutoBackupTrue(String status);
}
