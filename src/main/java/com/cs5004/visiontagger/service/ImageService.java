package com.cs5004.visiontagger.service;

import com.cs5004.visiontagger.model.DetectionResult;
import com.cs5004.visiontagger.model.Image;
import com.cs5004.visiontagger.model.ImageRecord;
import com.cs5004.visiontagger.model.Label;
import com.cs5004.visiontagger.model.LabelRecord;
import com.cs5004.visiontagger.repository.ImageRepository;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@Slf4j
public class ImageService {

    private final ImageAnalyzerService analyzerService;
    private final StorageService storageService;
    private final ImageRepository imageRepository;

    public ImageService(ImageAnalyzerService analyzerService,
                        StorageService storageService,
                        ImageRepository imageRepository) {
        this.analyzerService = analyzerService;
        this.storageService = storageService;
        this.imageRepository = imageRepository;
    }

    public DetectionResult uploadAndAnalyze(MultipartFile file, String userId, String description) {
        log.info("Processing image: {} for user: {}", file.getOriginalFilename(), userId);

        String contentHash = sha256(file);

        // Deduplication: return cached result if this exact image was already analyzed
        return imageRepository.findByUserIdAndContentHash(userId, contentHash)
                .map(existing -> {
                    log.info("Duplicate detected for hash {}, returning cached result", contentHash);
                    return toDetectionResult(existing);
                })
                .orElseGet(() -> {
                    String storagePath = storageService.store(file, userId);
                    Image image = new Image(userId, storagePath, description);
                    DetectionResult result = analyzerService.detect(image);

                    ImageRecord record = new ImageRecord(userId, storagePath, contentHash, description);
                    result.getLabels().forEach(label ->
                            record.addLabel(new LabelRecord(label.getName(), label.getConfidence())));
                    imageRepository.save(record);

                    return result;
                });
    }

    public List<Map<String, Object>> getUserHistory(String userId) {
        return imageRepository.findByUserIdOrderByUploadedAtDesc(userId)
                .stream()
                .map(this::toResponseMap)
                .collect(Collectors.toList());
    }

    public List<Map<String, Object>> searchImages(String userId, String query) {
        return imageRepository.search(userId, query)
                .stream()
                .map(this::toResponseMap)
                .collect(Collectors.toList());
    }

    public boolean isOwner(String userId, String key) {
        return imageRepository.existsByUserIdAndStoragePath(userId, key);
    }

    public String presignUrl(String key) {
        return storageService.presignUrl(key);
    }

    public byte[] loadImageBytes(String key) {
        return storageService.load(key);
    }

    // --- helpers ---

    private Map<String, Object> toResponseMap(ImageRecord record) {
        List<Map<String, String>> labels = record.getLabels().stream()
                .map(l -> Map.of("name", l.getName(), "confidence", String.valueOf(l.getConfidence())))
                .collect(Collectors.toList());

        return Map.of(
                "imageId", record.getId(),
                "storagePath", record.getStoragePath(),
                "description", record.getDescription() != null ? record.getDescription() : "",
                "detectedAt", record.getUploadedAt().toString(),
                "labels", labels
        );
    }

    private DetectionResult toDetectionResult(ImageRecord record) {
        List<Label> labels = record.getLabels().stream()
                .map(l -> new Label(l.getName(), l.getConfidence()))
                .collect(Collectors.toList());
        Image image = new Image(record.getUserId(), record.getStoragePath(), record.getDescription());
        return new DetectionResult(image, labels);
    }

    private String sha256(MultipartFile file) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(file.getBytes());
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        } catch (Exception e) {
            throw new RuntimeException("Failed to compute content hash", e);
        }
    }
}
