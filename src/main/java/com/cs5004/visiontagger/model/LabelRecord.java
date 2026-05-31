package com.cs5004.visiontagger.model;

import jakarta.persistence.*;

@Entity
@Table(name = "labels")
public class LabelRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private double confidence;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "image_id", nullable = false)
    private ImageRecord image;

    protected LabelRecord() {}

    public LabelRecord(String name, double confidence) {
        this.name = name;
        this.confidence = confidence;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public double getConfidence() { return confidence; }
    public ImageRecord getImage() { return image; }
    public void setImage(ImageRecord image) { this.image = image; }
}
