package com.cs5004.visiontagger.service;

import com.cs5004.visiontagger.model.DetectionResult;
import com.cs5004.visiontagger.model.Image;
import com.cs5004.visiontagger.model.Label;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
@Slf4j
public class OllamaVisionService implements ImageAnalyzerService {

    private static final String PROMPT =
            "List all objects, scenes, people, and activities visible in this image. " +
            "Respond with only a comma-separated list of short phrases, nothing else.";

    private final RestTemplate restTemplate;
    private final StorageService storageService;

    @Value("${ollama.base-url}")
    private String ollamaBaseUrl;

    public OllamaVisionService(RestTemplate restTemplate, StorageService storageService) {
        this.restTemplate = restTemplate;
        this.storageService = storageService;
    }

    @Override
    public DetectionResult detect(Image image) {
        log.info("Calling Ollama/LLaVA for: {}", image.getStoragePath());

        byte[] imageBytes = storageService.load(image.getStoragePath());
        String base64 = Base64.getEncoder().encodeToString(imageBytes);

        Map<String, Object> requestBody = Map.of(
                "model", "llava",
                "prompt", PROMPT,
                "images", List.of(base64),
                "stream", false
        );

        Map<?, ?> response;
        try {
            response = restTemplate.postForObject(ollamaBaseUrl + "/api/generate", requestBody, Map.class);
        } catch (Exception e) {
            log.error("Ollama request failed: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Local AI service (Ollama) is not available. Is it running?");
        }

        if (response == null || !response.containsKey("response")) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unexpected response from Ollama.");
        }

        String rawResponse = (String) response.get("response");
        log.info("Ollama returned: {}", rawResponse);

        List<Label> labels = Arrays.stream(rawResponse.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .map(name -> new Label(capitalize(name), 85.0))
                .collect(Collectors.toList());

        return new DetectionResult(image, labels);
    }

    private String capitalize(String s) {
        if (s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1).toLowerCase();
    }
}
