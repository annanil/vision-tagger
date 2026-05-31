package com.cs5004.visiontagger.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@Slf4j
public class LocalDiskStorageService implements StorageService {

    @Value("${storage.local.path}")
    private String basePath;

    @Override
    public String store(MultipartFile file, String userId) {
        String relativePath = userId + "/" + UUID.randomUUID() + "_" + file.getOriginalFilename();
        Path destination = Paths.get(basePath, relativePath);
        try {
            Files.createDirectories(destination.getParent());
            Files.write(destination, file.getBytes());
        } catch (IOException e) {
            throw new RuntimeException("Failed to write file to disk", e);
        }
        log.info("Stored locally: {}", destination);
        return relativePath;
    }

    @Override
    public byte[] load(String key) {
        try {
            return Files.readAllBytes(Paths.get(basePath, key));
        } catch (IOException e) {
            throw new RuntimeException("Failed to read file: " + key, e);
        }
    }

    @Override
    public String presignUrl(String key) {
        // Served by ImageController GET /api/images/file/{key}
        return "/api/images/file/" + key;
    }
}
