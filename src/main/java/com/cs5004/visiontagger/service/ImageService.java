package com.cs5004.visiontagger.service;

import com.cs5004.visiontagger.model.DetectionResult;
import com.cs5004.visiontagger.model.Image;
import com.cs5004.visiontagger.model.ImageRecord;
import com.cs5004.visiontagger.model.Label;
import com.cs5004.visiontagger.model.LabelRecord;
import com.cs5004.visiontagger.repository.ImageRepository;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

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

        byte[] content = readBytes(file);
        if (ImageType.mimeType(content).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Unsupported image format. Please upload a JPEG or PNG.");
        }
        String contentHash = sha256(content);

        // Deduplication: return cached result if this exact image was already analyzed
        return imageRepository.findByUserIdAndContentHash(userId, contentHash)
                .map(existing -> {
                    log.info("Duplicate detected for hash {}, returning cached result", contentHash);
                    return toDetectionResult(existing);
                })
                .orElseGet(() -> {
                    String storagePath = storageService.store(file, userId);
                    try {
                        return analyzeAndSave(userId, storagePath, contentHash, description);
                    } catch (RuntimeException e) {
                        // Without a database record nothing would ever reach this file again.
                        discard(storagePath, e);
                        throw e;
                    }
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

    private DetectionResult analyzeAndSave(String userId, String storagePath,
                                           String contentHash, String description) {
        Image image = new Image(userId, storagePath, description);
        DetectionResult result = analyzerService.detect(image);

        ImageRecord record = new ImageRecord(userId, storagePath, contentHash, description);
        result.getLabels().forEach(label ->
                record.addLabel(new LabelRecord(label.getName(), label.getConfidence())));
        imageRepository.save(record);

        return result;
    }

    /** Deletes a stored file after a failed upload, keeping the original error. */
    private void discard(String storagePath, RuntimeException cause) {
        try {
            storageService.delete(storagePath);
            log.info("Deleted {} after a failed upload", storagePath);
        } catch (RuntimeException e) {
            log.error("Could not delete {} after a failed upload", storagePath, e);
            cause.addSuppressed(e);
        }
    }

    private Map<String, Object> toResponseMap(ImageRecord record) {
        List<Map<String, String>> labels = record.getLabels().stream()
                .map(LabelRecord::toResponse)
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

    private byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read the upload", e);
        }
    }

    private String sha256(byte[] content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
