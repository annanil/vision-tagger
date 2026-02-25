package com.cs5004.visiontagger.service;

import com.cs5004.visiontagger.model.Image;
import com.cs5004.visiontagger.model.Label;
import com.cs5004.visiontagger.model.DetectionResult;

import java.util.*;

/**
 * A mock implementation of the ImageAnalyzerService interface.
 * It randomly generates labels and confidence values to simulate an AI image recognition service.
 * Uses a diverse set of labels covering various categories similar to AWS Rekognition.
 *
 * <p>Supports two modes:
 * <ul>
 *   <li><b>Demo Mode:</b> Pre-seeded labels for specific image paths (for presentation demos)</li>
 *   <li><b>Random Mode:</b> Randomly generated labels for all other images</li>
 * </ul>
 */
public class MockRekognitionService implements ImageAnalyzerService {
    // Label set covering multiple categories (animals, objects, scenes, activities, etc.)
    private static final String[] SAMPLE_LABELS = {
        // Animals
        "Animal", "Dog", "Cat", "Bird", "Horse", "Otter", "Fish", "Elephant", "Lion", "Bear",
        // Nature & Environment
        "Plant", "Flower", "Tree", "Sea", "Ocean", "Beach", "Mountain", "Forest", "Sky", "Water",
        // Food & Dining
        "Food", "Pizza", "Coffee", "Fruit", "Vegetable", "Dessert", "Restaurant", "Dining",
        // People & Activities
        "Person", "People", "Child", "Adult", "Sports", "Exercise", "Dancing", "Running",
        // Objects & Technology
        "Vehicle", "Car", "Bicycle", "Phone", "Computer", "Book", "Furniture", "Clothing",
        // Scenes & Settings
        "Indoor", "Outdoor", "Urban", "Nature", "Building", "Room", "Street", "Park"
    };

    /**
     * Pre-seeded demo labels for specific image paths.
     * These provide realistic, consistent results for presentation demos.
     *
     * <p>To add demo labels for a new image, use the filename (not full path) as the key.
     * For example: "winter-gear.jpg" → list of relevant labels
     */
    private static final Map<String, List<Label>> DEMO_LABELS = createDemoLabels();

    private static final Random random = new Random();
    private static final int MIN_LABELS = 3;
    private static final int MAX_LABELS = 15;
    private static final double MIN_CONFIDENCE = 30.0;
    private static final double MAX_CONFIDENCE = 100.0;

    /**
     * Initialize pre-seeded demo labels for presentation purposes.
     * Add or modify entries here to customize demo behavior.
     *
     * @return a map of filename → predefined labels
     */
    private static Map<String, List<Label>> createDemoLabels() {
        Map<String, List<Label>> demoLabels = new HashMap<>();

        // Winter cycling gear example - for demo
        List<Label> winterCyclingLabels = Arrays.asList(
            new Label("Bicycle", 97.0),
            new Label("Person", 94.0),
            new Label("Outdoor", 78.0),
            new Label("Winter", 66.0)
        );
        demoLabels.put("winter-cycling-gear.jpg", winterCyclingLabels);
        demoLabels.put("winter-cycling-gear.png", winterCyclingLabels);

        // Instagram bag example - for demo
        List<Label> instagramLabels = Arrays.asList(
            new Label("Handbag", 95.0),
            new Label("Fashion", 89.0),
            new Label("Leather", 79.0),
            new Label("Accessory", 71.0)
        );
        demoLabels.put("instagram-bag.jpg", instagramLabels);
        demoLabels.put("instagram-bag.png", instagramLabels);

        return demoLabels;
    }

    /**
     * Performs mock image detection by either using pre-seeded demo labels or
     * randomly generating labels and confidence scores.
     *
     * <p>This method simulates an image recognition service by:
     * <ol>
     *   <li>Checking if the image filename has pre-seeded demo labels</li>
     *   <li>If found, using those demo labels for consistent demo results</li>
     *   <li>Otherwise, generating random labels (3-15) from a predefined set</li>
     *   <li>Assigning random confidence scores (30-100%) for random mode</li>
     * </ol>
     *
     * <p>This dual-mode approach allows for:
     * <ul>
     *   <li>Realistic, consistent results during presentations/demos</li>
     *   <li>Random variety for testing and development</li>
     * </ul>
     *
     * @param image the image to analyze
     * @return a DetectionResult containing either demo or randomly generated labels
     * @throws IllegalArgumentException if image is null
     */
    @Override
    public DetectionResult detect(Image image) {
        if (image == null) {
            throw new IllegalArgumentException("Image cannot be null");
        }

        // Extract filename from storage path for demo label lookup
        String filename = extractFilename(image.getStoragePath());

        // Check if this image has pre-seeded demo labels
        if (DEMO_LABELS.containsKey(filename)) {
            return createDemoResult(image, DEMO_LABELS.get(filename));
        }

        // Otherwise, generate random labels (existing behavior)
        return generateRandomResult(image);
    }

    /**
     * Creates a DetectionResult using pre-seeded demo labels.
     *
     * @param image the image being analyzed
     * @param demoLabels the pre-defined labels to use
     * @return a DetectionResult with demo labels
     */
    private DetectionResult createDemoResult(Image image, List<Label> demoLabels) {
        return new DetectionResult(image, demoLabels);
    }

    /**
     * Generates a DetectionResult with random labels (original behavior).
     *
     * @param image the image being analyzed
     * @return a DetectionResult with randomly generated labels
     */
    private DetectionResult generateRandomResult(Image image) {
        // Generate 3-15 labels
        int labelCount = MIN_LABELS + random.nextInt(MAX_LABELS - MIN_LABELS + 1);

        // Shuffle and take first N labels for uniqueness
        List<String> availableLabels = new ArrayList<>(Arrays.asList(SAMPLE_LABELS));
        Collections.shuffle(availableLabels, random);

        // Build labels list
        List<Label> labels = new ArrayList<>();
        int count = Math.min(labelCount, availableLabels.size());
        for (int i = 0; i < count; i++) {
            String labelName = availableLabels.get(i);
            double confidence = MIN_CONFIDENCE + random.nextDouble() * (MAX_CONFIDENCE - MIN_CONFIDENCE);
            labels.add(new Label(labelName, confidence));
        }

        return new DetectionResult(image, labels);
    }

    /**
     * Extracts the filename from a full file path.
     * Handles both Unix-style (/) and Windows-style (\) path separators.
     *
     * @param path the full file path
     * @return the filename (last component of the path)
     */
    private String extractFilename(String path) {
        if (path == null || path.isEmpty()) {
            return "";
        }

        // Handle both Unix and Windows path separators
        int lastSlash = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));

        if (lastSlash >= 0 && lastSlash < path.length() - 1) {
            return path.substring(lastSlash + 1);
        }

        // If no path separator, the entire string is the filename
        return path;
    }
}
