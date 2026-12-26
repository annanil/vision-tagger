package com.cs5004.visiontagger.controller;

import com.cs5004.visiontagger.model.DetectionResult;
import com.cs5004.visiontagger.service.FileUrlSigner;
import com.cs5004.visiontagger.service.ImageService;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriUtils;

@Slf4j
@RestController
@RequestMapping("/api/images")
@CrossOrigin(origins = "http://localhost:3000")
public class ImageController {

    private final ImageService imageService;

    private final FileUrlSigner signer;

    public ImageController(ImageService imageService, FileUrlSigner signer) {
        this.imageService = imageService;
        this.signer = signer;
    }

    @PostMapping("/upload")
    public ResponseEntity<?> uploadImage(@RequestParam MultipartFile file,
                                         @RequestParam(required = false) String description,
                                         Authentication auth) throws IOException {
        String userId = (String) auth.getPrincipal();
        DetectionResult result = imageService.uploadAndAnalyze(file, userId, description);
        log.info("Processed upload: {} for user: {}", file.getOriginalFilename(), userId);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/history")
    public ResponseEntity<?> getUserHistory(Authentication auth) {
        String userId = (String) auth.getPrincipal();
        List<Map<String, Object>> result = imageService.getUserHistory(userId);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/search")
    public ResponseEntity<?> search(@RequestParam String q, Authentication auth) {
        String userId = (String) auth.getPrincipal();
        List<Map<String, Object>> result = imageService.searchImages(userId, q);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/presign")
    public ResponseEntity<String> presignUrl(@RequestParam String key, Authentication auth) {
        String userId = (String) auth.getPrincipal();
        // 404, not 403: don't confirm that someone else's key exists.
        if (!imageService.isOwner(userId, key)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(imageService.presignUrl(key));
    }

    /**
     * Serves locally-stored images when storage.backend=local. No login token is needed:
     * the signature shows the link came from presign or from a valid share link.
     */
    @GetMapping("/file/**")
    public ResponseEntity<byte[]> serveFile(jakarta.servlet.http.HttpServletRequest request,
                                            @RequestParam(defaultValue = "0") long expires,
                                            @RequestParam(required = false) String signature) {
        String prefix = "/api/images/file/";
        String key = UriUtils.decode(
                request.getRequestURI().substring(request.getContextPath().length() + prefix.length()),
                StandardCharsets.UTF_8);
        if (!signer.isValid(key, expires, signature)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        byte[] bytes = imageService.loadImageBytes(key);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(bytes);
    }
}
