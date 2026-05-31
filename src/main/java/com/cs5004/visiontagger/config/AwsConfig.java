package com.cs5004.visiontagger.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.services.rekognition.RekognitionClient;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Configuration
public class AwsConfig {

    @Bean
    @ConditionalOnProperty(name = "storage.backend", havingValue = "s3")
    public S3Client s3Client() {
        return S3Client.builder()
                .credentialsProvider(DefaultCredentialsProvider.create())
                .crossRegionAccessEnabled(true)
                .build();
    }

    @Bean
    @ConditionalOnProperty(name = "storage.backend", havingValue = "s3")
    public S3Presigner s3Presigner() {
        return S3Presigner.builder()
                .credentialsProvider(DefaultCredentialsProvider.create())
                .build();
    }

    @Bean
    @ConditionalOnProperty(name = "image.analyzer", havingValue = "rekognition")
    public RekognitionClient rekognitionClient() {
        return RekognitionClient.builder()
                .credentialsProvider(DefaultCredentialsProvider.create())
                .build();
    }
}
