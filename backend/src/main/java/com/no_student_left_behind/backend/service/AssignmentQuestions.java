package com.no_student_left_behind.backend.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

public final class AssignmentQuestions {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private AssignmentQuestions() {}

    public static List<String> parse(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            List<String> values = MAPPER.readValue(json, new TypeReference<>() {});
            if (values == null) return List.of();
            return values.stream().filter(q -> q != null && !q.isBlank()).toList();
        } catch (IOException e) {
            // Earlier uploads stored one problem statement per line.
            return Arrays.stream(json.split("\n")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        }
    }
}
