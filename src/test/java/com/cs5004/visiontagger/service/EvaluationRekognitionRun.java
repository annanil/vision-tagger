package com.cs5004.visiontagger.service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import software.amazon.awssdk.auth.credentials.ProfileCredentialsProvider;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.rekognition.RekognitionClient;
import software.amazon.awssdk.services.rekognition.model.DetectLabelsResponse;
import software.amazon.awssdk.services.rekognition.model.Image;
import tools.jackson.databind.ObjectMapper;

/**
 * Evaluation step, not a test: sends every sampled image to Rekognition. It costs money, so it runs only on request:
 *
 * <pre>mvn test -Dtest=EvaluationRekognitionRun -Deval.rekognition=true</pre>
 */
@EnabledIfSystemProperty(named = "eval.rekognition", matches = "true")
class EvaluationRekognitionRun {

    private static final Path ROOT = Path.of("evaluation");

    @Test
    void run() throws Exception {
        ObjectMapper json = new ObjectMapper();
        Path results = ROOT.resolve("results/rekognition.jsonl");
        Files.createDirectories(results.getParent());
        Set<String> done = new HashSet<>();
        if (Files.exists(results)) {
            for (String line : Files.readAllLines(results)) {
                done.add(json.readTree(line).get("file").asString());
            }
        }
        try (RekognitionClient client = RekognitionClient.builder()
                .region(Region.US_EAST_2)
                .credentialsProvider(ProfileCredentialsProvider.create(
                        System.getProperty("eval.profile", "vision-tagger")))
                .build()) {
            for (var entry : json.readTree(Files.readString(ROOT.resolve("sample.json")))) {
                String file = entry.get("file").asString();
                if (done.contains(file)) {
                    continue;
                }
                byte[] content = Files.readAllBytes(ROOT.resolve("data/images").resolve(file));
                String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
                if (!hash.equals(entry.get("sha256").asString())) {
                    throw new IllegalStateException(file + " does not match its checksum");
                }
                Map<String, Object> record = new LinkedHashMap<>();
                record.put("file", file);
                long started = System.nanoTime();
                try {
                    // The same limits as RekognitionService, with the bytes sent directly instead of through S3.
                    DetectLabelsResponse response = client.detectLabels(request -> request
                            .image(Image.builder().bytes(SdkBytes.fromByteArray(content)).build())
                            .maxLabels(10)
                            .minConfidence(70f));
                    record.put("ok", true);
                    record.put("model_version", response.labelModelVersion());
                    record.put("labels", response.labels().stream()
                            .map(l -> Map.of("name", l.name(), "confidence", l.confidence()))
                            .toList());
                } catch (software.amazon.awssdk.services.rekognition.model.InvalidImageFormatException
                         | software.amazon.awssdk.services.rekognition.model.ImageTooLargeException e) {
                    // About this image only. Anything else (credentials, throttling) stops the run.
                    record.put("ok", false);
                    record.put("error", e.getClass().getSimpleName());
                }
                record.put("seconds", Math.round((System.nanoTime() - started) / 1e7) / 100.0);
                Files.write(results, List.of(json.writeValueAsString(record)),
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
                Thread.sleep(250); // stays under 5 requests a second
            }
        }
    }
}
