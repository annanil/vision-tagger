package com.cs5004.visiontagger.model;

import java.util.Objects;

/**
 * Represents a label recognized from an image.
 * 
 * <p>A Label is an immutable value object containing a name (e.g., "Cat", "Person")
 * and a confidence score representing how certain the recognition system is about
 * this label (0.0 to 100.0 percent).
 * 
 * @author VisionTagger Team
 * @version 1.0
 */
public final class Label {

  /** The name of the detected label (e.g., "Cat", "Person", "Building"). */
  private final String name;
  
  /** Confidence as a percentage (0.0–100.0), or null for generative backends that don't score. */
  private final Double confidence;

  public Label(String name, Double confidence) {
    if (name == null || name.trim().isEmpty()) {
      throw new IllegalArgumentException("Label name cannot be null or empty");
    }
    if (confidence != null && (confidence < 0.0 || confidence > 100.0)) {
      throw new IllegalArgumentException("Confidence must be between 0.0 and 100.0");
    }
    this.name = name.trim();
    this.confidence = confidence;
  }

  public String getName() { return name; }

  /** Returns the confidence score, or null if the backend does not produce scores (e.g. Ollama). */
  public Double getConfidence() { return confidence; }

  @Override
  public String toString() {
    return confidence != null ? String.format("%s (%.2f%%)", name, confidence) : name;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof Label)) return false;
    Label other = (Label) o;
    return Objects.equals(confidence, other.confidence) && name.equals(other.name);
  }

  @Override
  public int hashCode() {
    return Objects.hash(name, confidence);
  }
}