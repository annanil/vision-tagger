package com.cs5004.visiontagger.service;

import com.cs5004.visiontagger.model.DetectionResult;
import com.cs5004.visiontagger.model.Image;
import com.cs5004.visiontagger.model.Label;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.services.rekognition.RekognitionClient;
import software.amazon.awssdk.services.rekognition.model.*;

@Service
@Slf4j
public class RekognitionService implements ImageAnalyzerService{
  private final RekognitionClient rekognitionClient;
  private final String bucketName;

  public RekognitionService(RekognitionClient rekognitionClient,
      @Value("${aws.s3.bucket}") String bucketName) {
    this.rekognitionClient = rekognitionClient;
    this.bucketName = bucketName;
  }

  @Override
  public DetectionResult detect(Image image) {
    log.info("Calling Rekognition for: {}", image.getStoragePath());

    S3Object s3Object = S3Object.builder()
        .bucket(bucketName)
        .name(image.getStoragePath())
        .build();

    software.amazon.awssdk.services.rekognition.model.Image rekognitionImage =
        software.amazon.awssdk.services.rekognition.model.Image.builder()
            .s3Object(s3Object)
            .build();

    DetectLabelsRequest request = DetectLabelsRequest.builder()
        .image(rekognitionImage)
        .maxLabels(10)
        .minConfidence(70f)
        .build();

    DetectLabelsResponse response;
    try {
      response = rekognitionClient.detectLabels(request);
    } catch (InvalidImageFormatException e) {
      throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
          "Unsupported image format. Please upload a JPEG or PNG.");
    } catch (ImageTooLargeException e) {
      throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,
          "Image is too large for analysis.");
    } catch (InvalidS3ObjectException e) {
      log.error("Rekognition could not access S3 object: {}", image.getStoragePath());
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
          "Could not access uploaded image for analysis.");
    } catch (RekognitionException e) {
      log.error("Rekognition error: {}", e.awsErrorDetails().errorMessage());
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
          "Image analysis failed.");
    }
    log.info("Rekognition returned {} labels", response.labels().size());

    List<Label> labels = new ArrayList<>();
    for (software.amazon.awssdk.services.rekognition.model.Label rekLabel
    : response.labels()) {
      Label label = new Label(rekLabel.name(), (double)rekLabel.confidence());
      labels.add(label);
    }
    return new DetectionResult(image, labels);
  }
}
