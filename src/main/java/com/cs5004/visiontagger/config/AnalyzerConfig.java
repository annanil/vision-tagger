package com.cs5004.visiontagger.config;

import com.cs5004.visiontagger.service.ImageAnalyzerService;
import com.cs5004.visiontagger.service.OllamaVisionService;
import com.cs5004.visiontagger.service.RekognitionService;
import com.cs5004.visiontagger.service.StorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;
import software.amazon.awssdk.services.rekognition.RekognitionClient;

@Configuration
public class AnalyzerConfig {

    @Bean
    @ConditionalOnProperty(name = "image.analyzer", havingValue = "rekognition")
    public ImageAnalyzerService rekognitionAnalyzer(RekognitionClient client,
            @Value("${aws.s3.bucket}") String bucketName) {
        return new RekognitionService(client, bucketName);
    }

    @Bean
    @ConditionalOnProperty(name = "image.analyzer", havingValue = "ollama", matchIfMissing = true)
    public ImageAnalyzerService ollamaAnalyzer(RestTemplate restTemplate, StorageService storageService) {
        return new OllamaVisionService(restTemplate, storageService);
    }
}
