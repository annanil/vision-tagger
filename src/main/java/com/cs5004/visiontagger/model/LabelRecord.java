package com.cs5004.visiontagger.model;

import jakarta.persistence.*;
import java.util.Map;

@Entity
@Table(name = "labels")
public class LabelRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = true)
    private Double confidence;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "image_id", nullable = false)
    private ImageRecord image;

    protected LabelRecord() {}

    /** The label as sent to the client. "confidence" is left out when the model gave no score. */
    public Map<String, String> toResponse() {
        return confidence == null
                ? Map.of("name", name)
                : Map.of("name", name, "confidence", String.valueOf(confidence));
    }

    public LabelRecord(String name, Double confidence) {
        this.name = name;
        this.confidence = confidence;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public Double getConfidence() { return confidence; }
    public ImageRecord getImage() { return image; }
    public void setImage(ImageRecord image) { this.image = image; }
}
