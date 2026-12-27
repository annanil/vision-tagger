package com.cs5004.visiontagger.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriUtils;

@Slf4j
public class LocalDiskStorageService implements StorageService {

    @Value("${storage.local.path}")
    private String basePath;

    private final FileUrlSigner signer;

    public LocalDiskStorageService(FileUrlSigner signer) {
        this.signer = signer;
    }

    @Override
    public String store(MultipartFile file, String userId) {
        String relativePath = userId + "/" + UUID.randomUUID() + "_" + Filenames.safe(file.getOriginalFilename());
        Path destination = resolve(relativePath);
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
    public void delete(String key) {
        try {
            Files.deleteIfExists(resolve(key));
        } catch (IOException e) {
            throw new RuntimeException("Failed to delete file: " + key, e);
        }
    }

    @Override
    public byte[] load(String key) {
        try {
            return Files.readAllBytes(resolve(key));
        } catch (IOException e) {
            throw new RuntimeException("Failed to read file: " + key, e);
        }
    }

    @Override
    public String presignUrl(String key) {
        // Served by ImageController GET /api/images/file/{key}
        long expires = signer.newExpiry();
        return "/api/images/file/" + UriUtils.encodePath(key, StandardCharsets.UTF_8)
                + "?expires=" + expires + "&signature=" + signer.sign(key, expires);
    }

    /** Refuses any key that would leave the storage directory. */
    private Path resolve(String key) {
        Path root = Paths.get(basePath).toAbsolutePath().normalize();
        Path path = root.resolve(key).normalize();
        if (!path.startsWith(root)) {
            throw new IllegalArgumentException("Key is outside the storage directory");
        }
        return path;
    }
}
