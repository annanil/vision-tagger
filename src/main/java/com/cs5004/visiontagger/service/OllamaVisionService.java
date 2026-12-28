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
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
public class OllamaVisionService implements ImageAnalyzerService {

    private static final String PROMPT =
            "List all objects, scenes, people, and activities visible in this image. " +
            "Respond with only a comma-separated list of short phrases, nothing else.";

    // A small model can repeat itself until its context is full, so bound what it may write.
    private static final Map<String, Object> OPTIONS =
            Map.of("num_predict", 256, "temperature", 0.2, "repeat_penalty", 1.1);

    /** Keeps a long or repetitive answer from filling the library with labels. */
    private static final int MAX_LABELS = 10;

    private final RestTemplate restTemplate;
    private final StorageService storageService;

    @Value("${ollama.base-url}")
    private String ollamaBaseUrl;

    @Value("${ollama.model}")
    private String model;

    public OllamaVisionService(RestTemplate restTemplate, StorageService storageService) {
        this.restTemplate = restTemplate;
        this.storageService = storageService;
    }

    @Override
    public DetectionResult detect(Image image) {
        log.info("Calling Ollama/{} for: {}", model, image.getStoragePath());

        byte[] imageBytes = storageService.load(image.getStoragePath());
        String base64 = Base64.getEncoder().encodeToString(imageBytes);

        Map<String, Object> requestBody = Map.of(
                "model", model,
                "prompt", PROMPT,
                "images", List.of(base64),
                "stream", false,
                "options", OPTIONS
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

        return new DetectionResult(image, parseLabels(rawResponse));
    }

    /** Splits the answer into at most {@value #MAX_LABELS} labels, each listed once. */
    static List<Label> parseLabels(String response) {
        return Arrays.stream(response.split("[,\\n]"))
                .map(s -> s.strip().replaceAll("\\.+$", ""))
                .filter(s -> !s.isBlank() && s.length() <= 60)
                // "No people" would make the photo match a search for "people".
                .filter(s -> !s.toLowerCase().startsWith("no "))
                .map(OllamaVisionService::capitalize)
                .distinct()
                .limit(MAX_LABELS)
                .map(name -> new Label(name, null))
                .collect(Collectors.toList());
    }

    private static String capitalize(String s) {
        if (s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1).toLowerCase();
    }
}
