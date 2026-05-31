package com.cs5004.visiontagger.config;

import com.cs5004.visiontagger.service.LocalDiskStorageService;
import com.cs5004.visiontagger.service.S3StorageService;
import com.cs5004.visiontagger.service.StorageService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class StorageConfig {

    @Bean
    @ConditionalOnProperty(name = "storage.backend", havingValue = "s3")
    public StorageService s3Storage(S3StorageService s) {
        return s;
    }

    @Bean
    @ConditionalOnProperty(name = "storage.backend", havingValue = "local", matchIfMissing = true)
    public StorageService localStorage(LocalDiskStorageService s) {
        return s;
    }
}
