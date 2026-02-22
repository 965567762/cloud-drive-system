package com.clouddrive.repository;

import com.clouddrive.entity.File;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface FileRepository extends JpaRepository<File, Long> {

    List<File> findByUserIdAndParentIdAndIsDeletedFalse(Long userId, Long parentId);

    Optional<File> findByIdAndUserId(Long id, Long userId);

    Optional<File> findByFileHash(String fileHash);

    @Query("SELECT f FROM File f WHERE f.userId = :userId AND f.isFolder = false AND f.fileHash = :fileHash AND f.isDeleted = false")
    List<File> findByUserIdAndFileHash(@Param("userId") Long userId, @Param("fileHash") String fileHash);

    @Query("SELECT SUM(f.fileSize) FROM File f WHERE f.userId = :userId AND f.isDeleted = false")
    Long calculateUsedStorage(@Param("userId") Long userId);

    List<File> findByUserIdAndSyncStatus(Long userId, String syncStatus);

    @Query("SELECT f FROM File f WHERE f.userId = :userId AND (f.name LIKE %:keyword% OR f.fileType LIKE %:keyword%) AND f.isDeleted = false")
    List<File> searchFiles(@Param("userId") Long userId, @Param("keyword") String keyword);

    List<File> findByUserIdAndParentIdIsNullAndIsDeletedFalse(Long userId);

    List<File> findByUserIdAndIsDeletedFalse(Long userId);

    List<File> findByUserIdAndParentIdAndIsDeletedTrue(Long userId, Long parentId);

    @Query("SELECT f FROM File f WHERE f.userId = :userId AND f.isDeleted = true ORDER BY f.deletedAt DESC")
    List<File> findByUserIdAndIsDeletedTrue(@Param("userId") Long userId);

    @Query("SELECT f FROM File f WHERE f.isDeleted = true AND f.deletedAt < :thresholdDate")
    List<File> findByIsDeletedTrueAndDeletedAtBefore(@Param("thresholdDate") LocalDateTime thresholdDate);

    @Query("SELECT f FROM File f WHERE f.userId = :userId AND f.parentId = :parentId AND f.name = :name AND f.isDeleted = false")
    List<File> findByUserIdAndParentIdAndName(@Param("userId") Long userId, @Param("parentId") Long parentId, @Param("name") String name);

    @Query("SELECT f FROM File f WHERE f.userId = :userId AND f.parentId IS NULL AND f.name = :name AND f.isDeleted = false")
    List<File> findByUserIdAndParentIdIsNullAndName(@Param("userId") Long userId, @Param("name") String name);
}

