package com.cs5004.visiontagger.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

class LabelRecordTest {

    @Test
    void responseLeavesOutAMissingScore() {
        assertEquals(Map.of("name", "Cat"), new LabelRecord("Cat", null).toResponse());
        assertEquals(Map.of("name", "Cat", "confidence", "91.5"), new LabelRecord("Cat", 91.5).toResponse());
    }
}
