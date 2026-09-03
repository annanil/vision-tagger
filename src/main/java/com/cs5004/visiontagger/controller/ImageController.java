package com.cs5004.visiontagger.controller;

import com.cs5004.visiontagger.model.DetectionResult;
import com.cs5004.visiontagger.service.ImageService;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@RestController
@RequestMapping("/api/images")
@CrossOrigin(origins = "http://localhost:3000")
public class ImageController {

    private final ImageService imageService;

    public ImageController(ImageService imageService) {
        this.imageService = imageService;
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
    public ResponseEntity<String> presignUrl(@RequestParam String key) {
        return ResponseEntity.ok(imageService.presignUrl(key));
    }

    /** Serves locally-stored images when storage.backend=local. */
    @GetMapping("/file/**")
    public ResponseEntity<byte[]> serveFile(jakarta.servlet.http.HttpServletRequest request) {
        String prefix = "/api/images/file/";
        String key = request.getRequestURI().substring(request.getContextPath().length() + prefix.length());
        byte[] bytes = imageService.loadImageBytes(key);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(bytes);
    }
}
