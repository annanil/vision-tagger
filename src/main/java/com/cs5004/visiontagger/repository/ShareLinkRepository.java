package com.cs5004.visiontagger.repository;

import com.cs5004.visiontagger.model.ShareLink;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShareLinkRepository extends JpaRepository<ShareLink, String> {

    Optional<ShareLink> findByToken(String token);
}
