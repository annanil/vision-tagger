package com.cs5004.visiontagger.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.cs5004.visiontagger.model.ImageRecord;
import com.cs5004.visiontagger.repository.ImageRepository;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

class ImageServiceTest {

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1, 2};

    private final ImageAnalyzerService analyzer = mock(ImageAnalyzerService.class);
    private final StorageService storage = mock(StorageService.class);
    private final ImageRepository images = mock(ImageRepository.class);
    private final ImageService service = new ImageService(analyzer, storage, images);

    private static MockMultipartFile upload(byte[] content) {
        return new MockMultipartFile("file", "photo.jpg", "image/jpeg", content);
    }

    @Test
    void aFileThatOnlyClaimsToBeAnImageIsRefusedBeforeItIsStored() {
        byte[] html = "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8);

        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.uploadAndAnalyze(upload(html), "alice", null));

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, e.getStatusCode());
        verifyNoInteractions(storage, analyzer, images);
    }

    @Test
    void jpegAndPngAreRecognisedFromTheirBytes() {
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0};

        assertEquals("image/jpeg", ImageType.mimeType(JPEG).orElseThrow());
        assertEquals("image/png", ImageType.mimeType(png).orElseThrow());
        assertFalse(ImageType.mimeType(new byte[0]).isPresent());
    }

    @Test
    void theStoredFileIsRemovedWhenAnalysisFails(@TempDir Path directory) throws Exception {
        LocalDiskStorageService disk = new LocalDiskStorageService(null);
        ReflectionTestUtils.setField(disk, "basePath", directory.toString());
        ResponseStatusException failure = new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        when(analyzer.detect(any())).thenThrow(failure);

        assertSame(failure, assertThrows(ResponseStatusException.class,
                () -> new ImageService(analyzer, disk, images).uploadAndAnalyze(upload(JPEG), "alice", null)));

        try (var files = Files.list(directory.resolve("alice"))) {
            assertEquals(0, files.count());
        }
    }

    @Test
    void theStoredFileIsRemovedWhenSavingTheRecordFails() {
        when(storage.store(any(), any())).thenReturn("alice/key");
        when(analyzer.detect(any())).thenAnswer(call ->
                new com.cs5004.visiontagger.model.DetectionResult(call.getArgument(0), java.util.List.of()));
        when(images.save(any(ImageRecord.class))).thenThrow(new IllegalStateException("database down"));

        assertThrows(IllegalStateException.class,
                () -> service.uploadAndAnalyze(upload(JPEG), "alice", null));

        verify(storage).delete("alice/key");
    }

    @Test
    void aFailedCleanupKeepsTheOriginalError() {
        when(storage.store(any(), any())).thenReturn("alice/key");
        ResponseStatusException failure = new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        when(analyzer.detect(any())).thenThrow(failure);
        doThrow(new IllegalStateException("access denied")).when(storage).delete("alice/key");

        assertSame(failure, assertThrows(ResponseStatusException.class,
                () -> service.uploadAndAnalyze(upload(JPEG), "alice", null)));
    }
}
