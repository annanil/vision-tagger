package com.cs5004.visiontagger.controller;

import com.cs5004.visiontagger.model.DetectionResult;
import com.cs5004.visiontagger.service.ImageService;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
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

  // Post /api/images/upload
  @PostMapping("/upload")
  public ResponseEntity<?> uploadImage(@RequestParam MultipartFile file,
      @RequestParam String userId,
      @RequestParam(value = "description", required = false) String description)
      throws IOException {
    // TODO
    DetectionResult result = imageService.uploadAndAnalyze(file, userId, description);
    log.info("Received file: {} from user: {}", file.getOriginalFilename(), userId);
    return ResponseEntity.ok(result);
  }

  // Get /api/images/user/{userId}
  @GetMapping("/user/{userId}")
  public ResponseEntity<?> getUserHistory(@PathVariable String userId) {
    // TODO: call imageService, return results
    List<Map<String, Object>> result = imageService.getUserHistory(userId);
    return ResponseEntity.ok(result);
  }

  // Get /api/images/{id}
  @GetMapping("/{id}")
  public ResponseEntity<?> getImage(@PathVariable String id) {
    // TODO
    return ResponseEntity.ok("get image: " + id);
  }

  @GetMapping("/presign")
  public ResponseEntity<String> presignUrl(@RequestParam String key) {
    return ResponseEntity.ok(imageService.presignUrl(key));
  }
}