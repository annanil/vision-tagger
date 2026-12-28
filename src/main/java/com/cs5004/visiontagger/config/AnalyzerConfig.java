package com.cs5004.visiontagger.config;

import com.cs5004.visiontagger.service.ImageAnalyzerService;
import com.cs5004.visiontagger.service.OllamaVisionService;
import com.cs5004.visiontagger.service.StorageService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class AnalyzerConfig {

    @Bean
    public ImageAnalyzerService analyzer(RestTemplate restTemplate, StorageService storageService) {
        return new OllamaVisionService(restTemplate, storageService);
    }
}
