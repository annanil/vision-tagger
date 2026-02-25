package com.cs5004.visiontagger.service;

import com.cs5004.visiontagger.model.Image;
import com.cs5004.visiontagger.model.DetectionResult;

/**
 * Interface for analyzing images and returning detected labels.
 * Implementations can be mock (for testing) or real cloud-based services.
 */
public interface ImageAnalyzerService {

    /**
     * Perform detection on the given image.
     *
     * @param image  the image to detect
     * @return a DetectionResult containing detected labels
     */
    DetectionResult detect(Image image);
}
