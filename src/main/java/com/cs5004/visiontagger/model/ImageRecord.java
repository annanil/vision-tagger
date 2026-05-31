package com.cs5004.visiontagger.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "images")
public class ImageRecord {

    @Id
    @Column(columnDefinition = "VARCHAR(36)")
    private String id;

    @Column(nullable = false)
    private String userId;

    @Column(nullable = false)
    private String storagePath;

    @Column(length = 64)
    private String contentHash;

    private String description;

    @Column(nullable = false)
    private LocalDateTime uploadedAt;

    @OneToMany(mappedBy = "image", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<LabelRecord> labels = new ArrayList<>();

    protected ImageRecord() {}

    public ImageRecord(String userId, String storagePath, String contentHash, String description) {
        this.id = UUID.randomUUID().toString();
        this.userId = userId;
        this.storagePath = storagePath;
        this.contentHash = contentHash;
        this.description = description;
        this.uploadedAt = LocalDateTime.now();
    }

    public String getId() { return id; }
    public String getUserId() { return userId; }
    public String getStoragePath() { return storagePath; }
    public String getContentHash() { return contentHash; }
    public String getDescription() { return description; }
    public LocalDateTime getUploadedAt() { return uploadedAt; }
    public List<LabelRecord> getLabels() { return labels; }

    public void addLabel(LabelRecord label) {
        labels.add(label);
        label.setImage(this);
    }
}
