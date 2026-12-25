package com.cs5004.visiontagger.config;

import com.cs5004.visiontagger.service.FileUrlSigner;
import com.cs5004.visiontagger.service.LocalDiskStorageService;
import com.cs5004.visiontagger.service.S3StorageService;
import com.cs5004.visiontagger.service.StorageService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Configuration
public class StorageConfig {

    @Bean
    @ConditionalOnProperty(name = "storage.backend", havingValue = "s3")
    public StorageService s3Storage(S3Client s3Client, S3Presigner s3Presigner) {
        return new S3StorageService(s3Client, s3Presigner);
    }

    @Bean
    @ConditionalOnProperty(name = "storage.backend", havingValue = "local", matchIfMissing = true)
    public StorageService localStorage(FileUrlSigner signer) {
        return new LocalDiskStorageService(signer);
    }
}
