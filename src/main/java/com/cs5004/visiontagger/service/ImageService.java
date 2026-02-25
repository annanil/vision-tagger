package com.cs5004.visiontagger.service;

import com.cs5004.visiontagger.model.DetectionResult;
import com.cs5004.visiontagger.model.Image;
import java.io.IOException;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

@Service
@Slf4j
public class ImageService {

  private final DynamoDbService dynamoDbService;
  private final S3Client s3Client;
  private final RekognitionService rekognitionService;
  private final S3Presigner s3Presigner;

  @Value("${aws.s3.bucket}")
  private String bucketName;

  public ImageService(S3Client s3Client, RekognitionService rekognitionService, DynamoDbService dynamoDbService, S3Presigner s3Presigner) {
    this.s3Client = s3Client;
    this.rekognitionService = rekognitionService;
    this.dynamoDbService = dynamoDbService;
    this.s3Presigner = s3Presigner;
  }

  public DetectionResult uploadAndAnalyze(MultipartFile file, String userId, String description)
      throws IOException {
    log.info("Processing image: {} for user: {}", file.getOriginalFilename(), userId);
    // TODO: save file, analyze it, return result
    String s3Key = uploadToS3(file, userId);
    Image image = new Image(userId, s3Key, description);
    DetectionResult result = rekognitionService.detect(image);
    dynamoDbService.save(result);
    return result;
  }

  public List<Map<String, Object>> getUserHistory(String userId) {
    return dynamoDbService.getResultsByUser(userId).stream()
        .map(item -> {
          Map<String, Object> result = new HashMap<>();
          result.put("imageId", item.get("imageId").s());
          result.put("storagePath", item.get("storagePath").s());
          result.put("detectedAt", item.get("detectedAt").s());

          List<Map<String, String>> labels = item.get("labels").l()
              .stream()
              .map(labelAttr -> Map.of(
                  "name", labelAttr.m().get("name").s(),
                  "confidence", labelAttr.m().get("confidence").n()
              ))
              .collect(Collectors.toList());

          result.put("labels", labels);
          return result;
        })
        .collect(Collectors.toList());
  }

  public String presignUrl(String s3Key) {
    GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
        .signatureDuration(Duration.ofMinutes(15))
        .getObjectRequest(r -> r.bucket(bucketName).key(s3Key))
        .build();
    return s3Presigner.presignGetObject(presignRequest).url().toString();
  }

  private String uploadToS3(MultipartFile file, String userId) throws IOException {
    // S3 key: userId/uuid_originalFilename
    String s3Key = userId + "/" + UUID.randomUUID() + "_" + file.getOriginalFilename();

    PutObjectRequest request = PutObjectRequest.builder()
        .bucket(bucketName)
        .key(s3Key)
        .contentType(file.getContentType())
        .build();

    s3Client.putObject(request, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));

    log.info("Uploaded to S3: {}/{}", bucketName, s3Key);
    return s3Key;
  }
}
