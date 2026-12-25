package com.cs5004.visiontagger.repository;

import com.cs5004.visiontagger.model.ImageRecord;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ImageRepository extends JpaRepository<ImageRecord, String> {

    List<ImageRecord> findByUserIdOrderByUploadedAtDesc(String userId);

    Optional<ImageRecord> findByUserIdAndContentHash(String userId, String contentHash);

    boolean existsByUserIdAndStoragePath(String userId, String storagePath);

    @Query("SELECT DISTINCT i FROM ImageRecord i LEFT JOIN i.labels l WHERE i.userId = :userId AND (LOWER(l.name) LIKE LOWER(CONCAT('%',:q,'%')) OR LOWER(i.description) LIKE LOWER(CONCAT('%',:q,'%')))")
    List<ImageRecord> search(@Param("userId") String userId, @Param("q") String q);
}
