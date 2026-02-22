package com.clouddrive.repository;

import com.clouddrive.entity.ShareLink;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ShareLinkRepository extends JpaRepository<ShareLink, Long> {

    Optional<ShareLink> findByLinkToken(String linkToken);

    List<ShareLink> findByUserIdAndIsActiveTrue(Long userId);

    List<ShareLink> findByFileId(Long fileId);

    boolean existsByLinkToken(String linkToken);
}
