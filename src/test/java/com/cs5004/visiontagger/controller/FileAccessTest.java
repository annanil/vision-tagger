package com.cs5004.visiontagger.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cs5004.visiontagger.service.FileUrlSigner;
import com.cs5004.visiontagger.service.ImageService;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** Alice owns one file; Bob must not be able to get a link to it or read it. */
class FileAccessTest {

    private static final String KEY = "alice/123_my photo.png";

    @TempDir Path dir;

    private final FileUrlSigner signer = new FileUrlSigner("test-secret-that-is-long-enough-123456");
    private final ImageService imageService = mock(ImageService.class);
    private MockMvc mvc;

    @BeforeEach
    void setUp() throws Exception {
        Files.createDirectories(dir.resolve("alice"));
        Files.writeString(dir.resolve(KEY), "alice-private-bytes");
        when(imageService.isOwner("alice", KEY)).thenReturn(true);
        when(imageService.loadImageBytes(KEY)).thenReturn(Files.readAllBytes(dir.resolve(KEY)));
        mvc = MockMvcBuilders.standaloneSetup(new ImageController(imageService, signer)).build();
    }

    private static UsernamePasswordAuthenticationToken as(String user) {
        return new UsernamePasswordAuthenticationToken(user, null, java.util.List.of());
    }

    private String link(long expires, String signature) {
        return "/api/images/file/alice/123_my%20photo.png?expires=" + expires + "&signature=" + signature;
    }

    @Test
    void ownerGetsALinkAndOtherUsersDoNot() throws Exception {
        when(imageService.presignUrl(KEY)).thenReturn("signed-link");

        mvc.perform(get("/api/images/presign").param("key", KEY).principal(as("alice")))
                .andExpect(status().isOk())
                .andExpect(content().string("signed-link"));
        mvc.perform(get("/api/images/presign").param("key", KEY).principal(as("bob")))
                .andExpect(status().isNotFound());
    }

    @Test
    void validSignatureServesTheFile() throws Exception {
        long expires = signer.newExpiry();

        mvc.perform(get(URI.create(link(expires, signer.sign(KEY, expires)))))
                .andExpect(status().isOk())
                .andExpect(content().string("alice-private-bytes"));
    }

    @Test
    void missingWrongOrExpiredSignatureIsRefused() throws Exception {
        long expires = signer.newExpiry();

        mvc.perform(get(URI.create("/api/images/file/alice/123_my%20photo.png")))
                .andExpect(status().isForbidden());
        mvc.perform(get(URI.create(link(expires, signer.sign("bob/other.png", expires)))))
                .andExpect(status().isForbidden());
        mvc.perform(get(URI.create(link(expires + 60, signer.sign(KEY, expires)))))
                .andExpect(status().isForbidden());
        mvc.perform(get(URI.create(link(1, signer.sign(KEY, 1)))))
                .andExpect(status().isForbidden());
    }
}
