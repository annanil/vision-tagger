package com.cs5004.visiontagger.controller;

import com.cs5004.visiontagger.model.ImageRecord;
import com.cs5004.visiontagger.model.LabelRecord;
import com.cs5004.visiontagger.model.ShareLink;
import com.cs5004.visiontagger.repository.ImageRepository;
import com.cs5004.visiontagger.repository.ShareLinkRepository;
import com.cs5004.visiontagger.service.StorageService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@CrossOrigin(origins = "http://localhost:3000")
public class ShareController {

    private final ShareLinkRepository shareLinkRepository;
    private final ImageRepository imageRepository;
    private final StorageService storageService;
    private final PasswordEncoder passwordEncoder;

    public ShareController(ShareLinkRepository shareLinkRepository,
                           ImageRepository imageRepository,
                           StorageService storageService,
                           PasswordEncoder passwordEncoder) {
        this.shareLinkRepository = shareLinkRepository;
        this.imageRepository = imageRepository;
        this.storageService = storageService;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/api/images/{imageId}/share")
    public ResponseEntity<?> createShareLink(@PathVariable String imageId,
                                             @RequestBody(required = false) Map<String, Object> body,
                                             Authentication auth) {
        String userId = (String) auth.getPrincipal();

        return imageRepository.findById(imageId)
                .filter(img -> img.getUserId().equals(userId))
                .map(img -> {
                    Object hoursValue = body != null ? body.getOrDefault("expiresInHours", 72) : 72;
                    Object codeValue = body != null ? body.get("accessCode") : null;
                    if (!(hoursValue instanceof Integer hours)) {
                        return ResponseEntity.badRequest().body(Map.of("error", "expiresInHours must be a whole number"));
                    }
                    if (codeValue != null && !(codeValue instanceof String)) {
                        return ResponseEntity.badRequest().body(Map.of("error", "accessCode must be text"));
                    }
                    String accessCode = (String) codeValue;

                    LocalDateTime expiresAt = LocalDateTime.now().plusHours(hours);
                    String hashCode = accessCode != null ? passwordEncoder.encode(accessCode) : null;

                    ShareLink link = new ShareLink(imageId, userId, expiresAt, hashCode);
                    shareLinkRepository.save(link);

                    String shareUrl = "/api/share/" + link.getToken();
                    return ResponseEntity.ok(Map.of("token", link.getToken(), "shareUrl", shareUrl, "expiresAt", expiresAt.toString()));
                })
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Image not found")));
    }

    @GetMapping("/api/share/{token}")
    public ResponseEntity<?> accessShare(@PathVariable String token,
                                         @RequestParam(required = false) String code) {
        return shareLinkRepository.findByToken(token)
                .map(link -> {
                    if (link.isExpired()) {
                        return ResponseEntity.status(HttpStatus.GONE)
                                .body(Map.of("error", "This share link has expired"));
                    }
                    if (link.getAccessCodeHash() != null) {
                        if (code == null || !passwordEncoder.matches(code, link.getAccessCodeHash())) {
                            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                                    .body(Map.of("error", "Invalid access code"));
                        }
                    }
                    return imageRepository.findById(link.getImageId())
                            .map(img -> {
                                String imageUrl = storageService.presignUrl(img.getStoragePath());
                                List<Map<String, String>> labels = img.getLabels().stream()
                                        .map(LabelRecord::toResponse)
                                        .collect(Collectors.toList());
                                return ResponseEntity.ok(Map.of(
                                        "imageUrl", imageUrl,
                                        "labels", labels,
                                        "description", img.getDescription() != null ? img.getDescription() : ""
                                ));
                            })
                            .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND)
                                    .body(Map.of("error", "Image no longer exists")));
                })
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Share link not found")));
    }
}
