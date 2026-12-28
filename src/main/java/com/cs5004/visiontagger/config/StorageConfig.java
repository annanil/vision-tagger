package com.cs5004.visiontagger.config;

import com.cs5004.visiontagger.service.FileUrlSigner;
import com.cs5004.visiontagger.service.LocalDiskStorageService;
import com.cs5004.visiontagger.service.StorageService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class StorageConfig {

    @Bean
    public StorageService storage(FileUrlSigner signer) {
        return new LocalDiskStorageService(signer);
    }
}
