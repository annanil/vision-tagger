package com.cs5004.visiontagger.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

class LocalDiskStorageServiceTest {

    @TempDir Path dir;

    private LocalDiskStorageService storage() {
        LocalDiskStorageService storage =
                new LocalDiskStorageService(new FileUrlSigner("test-secret-that-is-long-enough-123456"));
        ReflectionTestUtils.setField(storage, "basePath", dir.resolve("images").toString());
        return storage;
    }

    @Test
    void uploadedFilenameCannotChangeTheFolder() {
        String key = storage().store(
                new MockMultipartFile("file", "/x/../../../../escaped.png", "image/png", new byte[] {1}), "alice");

        assertTrue(key.matches("alice/[0-9a-f-]{36}_escaped\\.png"), key);
        assertTrue(Files.exists(dir.resolve("images").resolve(key)));
    }

    @Test
    void keysOutsideTheStorageFolderAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> storage().load("../secret.txt"));
        assertThrows(IllegalArgumentException.class, () -> storage().load("/etc/hosts"));
    }

    @Test
    void safeNames() {
        assertEquals("c.png", Filenames.safe("a\\b\\c.png"));
        assertEquals("my_photo.png", Filenames.safe("my photo.png"));
        assertEquals("照片.jpg", Filenames.safe("照片.jpg"));
        assertEquals("upload", Filenames.safe(".."));
        assertEquals("upload", Filenames.safe(null));
    }
}
