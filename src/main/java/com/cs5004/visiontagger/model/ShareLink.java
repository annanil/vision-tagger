package com.cs5004.visiontagger.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "share_links")
public class ShareLink {

    @Id
    @Column(columnDefinition = "VARCHAR(36)")
    private String token;

    @Column(nullable = false)
    private String imageId;

    @Column(nullable = false)
    private String userId;

    private LocalDateTime expiresAt;

    private String accessCodeHash;

    protected ShareLink() {}

    public ShareLink(String imageId, String userId, LocalDateTime expiresAt, String accessCodeHash) {
        this.token = UUID.randomUUID().toString();
        this.imageId = imageId;
        this.userId = userId;
        this.expiresAt = expiresAt;
        this.accessCodeHash = accessCodeHash;
    }

    public String getToken() { return token; }
    public String getImageId() { return imageId; }
    public String getUserId() { return userId; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public String getAccessCodeHash() { return accessCodeHash; }

    public boolean isExpired() {
        return expiresAt != null && LocalDateTime.now().isAfter(expiresAt);
    }
}
