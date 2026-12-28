package com.cs5004.visiontagger.service;

import com.cs5004.visiontagger.model.ImageRecord;
import com.cs5004.visiontagger.model.Label;
import com.cs5004.visiontagger.model.LabelRecord;
import com.cs5004.visiontagger.repository.ImageRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Evaluation step, not a test: parses the saved answers as the app does, saves them, and runs every query through
 * the app's own search. Needs the database; everything it saves is rolled back.
 *
 * <pre>mvn test -Dtest=EvaluationSearchRun -Deval.search=true</pre>
 */
@SpringBootTest
@Transactional
@EnabledIfSystemProperty(named = "eval.search", matches = "true")
class EvaluationSearchRun {

    @Autowired
    private ImageRepository images;

    private final ObjectMapper json = new ObjectMapper();

    @Test
    void run() throws Exception {
        Path root = Path.of("evaluation");
        Path results = Path.of(System.getProperty("eval.results", "evaluation/results"));
        JsonNode config = json.readTree(Files.readString(root.resolve("queries.json")));
        List<String> queries = new ArrayList<>();
        config.get("object_queries").forEach(q -> queries.add(q.asString()));
        config.get("absent_queries").forEach(q -> queries.add(q.asString()));
        queries.addAll(config.get("scene_queries").propertyNames());

        Map<String, Object> output = new LinkedHashMap<>();
        for (String model : List.of("qwen", "rekognition")) {
            String userId = "eval-" + UUID.randomUUID().toString().substring(0, 20);
            Map<String, List<String>> labelsByFile = new LinkedHashMap<>();
            for (String line : Files.readAllLines(results.resolve(model + ".jsonl"))) {
                JsonNode answer = json.readTree(line);
                String file = answer.get("file").asString();
                List<Label> labels = parse(model, answer);
                ImageRecord record = new ImageRecord(userId, file, null, null);
                labels.forEach(l -> record.addLabel(new LabelRecord(l.getName(), l.getConfidence())));
                images.save(record);
                labelsByFile.put(file, labels.stream().map(Label::getName).toList());
            }
            images.flush();
            Map<String, List<String>> hits = new LinkedHashMap<>();
            for (String query : queries) {
                hits.put(query, images.search(userId, query).stream()
                        .map(ImageRecord::getStoragePath).sorted().toList());
            }
            output.put(model, Map.of("labels", labelsByFile, "hits", hits));
        }
        Files.writeString(results.resolve("search.json"), json.writeValueAsString(output));
    }

    private List<Label> parse(String model, JsonNode answer) {
        if (!answer.get("ok").asBoolean()) {
            return List.of();
        }
        if (model.equals("qwen")) {
            return OllamaVisionService.parseLabels(answer.get("response").asString());
        }
        List<Label> labels = new ArrayList<>();
        answer.get("labels").forEach(l ->
                labels.add(new Label(l.get("name").asString(), l.get("confidence").asDouble())));
        return labels;
    }
}
