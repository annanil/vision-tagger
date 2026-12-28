package com.cs5004.visiontagger.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.cs5004.visiontagger.model.Label;
import java.util.List;
import org.junit.jupiter.api.Test;

class OllamaLabelsTest {

    private static List<String> names(String response) {
        return OllamaVisionService.parseLabels(response).stream().map(Label::getName).toList();
    }

    @Test
    void repeatedPhrasesBecomeOneLabel() {
        assertEquals(List.of("Burger", "Fries"), names(" burger, Fries, " + "burger, fries, ".repeat(500)));
    }

    @Test
    void statementsOfAbsenceAreNotLabels() {
        assertEquals(List.of("Burger", "Notebook"), names("burger, No people, notebook"));
    }

    @Test
    void atMostTenLabelsAreKept() {
        assertEquals(10, names("a,b,c,d,e,f,g,h,i,j,k,l").size());
    }

    @Test
    void emptyPiecesFullStopsAndRamblingAreDropped() {
        assertEquals(List.of("Dog", "Grass"), names("dog,, \ngrass.\n" + "x".repeat(61)));
    }
}
