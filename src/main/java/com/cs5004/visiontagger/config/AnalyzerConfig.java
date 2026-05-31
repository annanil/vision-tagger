package com.cs5004.visiontagger.config;

import com.cs5004.visiontagger.service.ImageAnalyzerService;
import com.cs5004.visiontagger.service.OllamaVisionService;
import com.cs5004.visiontagger.service.RekognitionService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AnalyzerConfig {

    @Bean
    @ConditionalOnProperty(name = "image.analyzer", havingValue = "rekognition")
    public ImageAnalyzerService rekognitionAnalyzer(RekognitionService s) {
        return s;
    }

    @Bean
    @ConditionalOnProperty(name = "image.analyzer", havingValue = "ollama", matchIfMissing = true)
    public ImageAnalyzerService ollamaAnalyzer(OllamaVisionService s) {
        return s;
    }
}
