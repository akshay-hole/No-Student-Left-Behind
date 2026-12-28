package com.no_student_left_behind.backend.service.impl;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Each call owns its route and model label, including when several features run concurrently. */
@Component
@RequiredArgsConstructor
@Slf4j
public class AiRouter {
    private enum Provider { GEMINI, GROQ }

    enum Feature {
        DIAGNOSIS(Provider.GEMINI), CAREER(Provider.GEMINI),
        STUDY_GUIDE(Provider.GROQ), QUIZ(Provider.GROQ), PRACTICE(Provider.GROQ);

        final List<Provider> route;

        Feature(Provider first) {
            route = List.of(first, first == Provider.GEMINI ? Provider.GROQ : Provider.GEMINI);
        }
    }

    @FunctionalInterface
    interface Decoder<T> {
        Optional<T> validate(JsonNode json, String model) throws IOException;
    }

    private final ObjectMapper mapper;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    @Value("${app.ai.provider:auto}")
    private String mode = "auto";

    @Value("${app.ai.gemini.api-key:}")
    private String geminiApiKey;

    @Value("${app.ai.gemini.model:gemini-flash-lite-latest}")
    private String geminiModel;

    @Value("${app.ai.gemini.base-url:https://generativelanguage.googleapis.com/v1beta/models/}")
    private String geminiBaseUrl;

    @Value("${app.ai.groq.api-key:}")
    private String groqApiKey;

    @Value("${app.ai.groq.model:openai/gpt-oss-120b}")
    private String groqModel;

    @Value("${app.ai.groq.base-url:https://api.groq.com/openai/v1/chat/completions}")
    private String groqBaseUrl;

    @Value("${app.ai.request-timeout-seconds:12}")
    private int requestTimeoutSeconds = 12;

    long waitSeconds() {
        return 2L * requestTimeoutSeconds + 5;
    }

    /** Try each configured provider at most once. A 200 response still needs feature validation. */
    <T> Optional<T> generate(Feature feature, String prompt, Decoder<T> decoder) {
        for (Provider provider : feature.route) {
            if (Thread.currentThread().isInterrupted()) break;
            if (!"auto".equalsIgnoreCase(mode) && !provider.name().equalsIgnoreCase(mode)) continue;
            boolean gemini = provider == Provider.GEMINI;
            String key = gemini ? geminiApiKey : groqApiKey;
            if (key == null || key.isBlank()) continue;
            String label = gemini ? "Google Gemini (" + geminiModel + ")" : "Groq (" + groqModel + ")";
            try {
                HttpRequest request = gemini ? geminiRequest(prompt) : groqRequest(prompt);
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() != 200) {
                    log.warn("{} {} returned HTTP {}", feature, provider, response.statusCode());
                    continue;
                }
                JsonNode envelope = mapper.readTree(response.body());
                String raw = envelope.at(gemini ? "/candidates/0/content/parts/0/text" : "/choices/0/message/content").asText("");
                if (!raw.isBlank()) {
                    JsonNode json = mapper.reader().with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                            .readTree(cleanJsonString(raw));
                    if (json != null && (json.isObject() || json.isArray())) {
                        Optional<T> result = decoder.validate(json, label);
                        if (result.isPresent()) return result;
                    }
                }
                log.warn("{} {} returned unusable content", feature, provider);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                break;
            } catch (IOException | RuntimeException ex) {
                // Provider errors and parser messages can contain academic data or credentials.
                log.warn("{} {} failed ({})", feature, provider, ex.getClass().getSimpleName());
            }
        }
        return Optional.empty();
    }

    private HttpRequest geminiRequest(String prompt) throws IOException {
        return request(geminiBaseUrl + geminiModel + ":generateContent", Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                "generationConfig", Map.of("response_mime_type", "application/json", "temperature", 0.2)))
                .header("x-goog-api-key", geminiApiKey).build();
    }

    private HttpRequest groqRequest(String prompt) throws IOException {
        return request(groqBaseUrl, Map.of(
                "model", groqModel,
                "messages", List.of(
                        Map.of("role", "system", "content", "You are an academic assistant. Always respond with valid JSON."),
                        Map.of("role", "user", "content", prompt)),
                "response_format", Map.of("type", "json_object"),
                "temperature", 0.2))
                .header("Authorization", "Bearer " + groqApiKey).build();
    }

    private HttpRequest.Builder request(String url, Map<String, ?> body) throws IOException {
        return HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(requestTimeoutSeconds))
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)));
    }

    private String cleanJsonString(String raw) {
        if (raw == null) return "";
        String s = raw.trim();
        if (s.startsWith("```json")) {
            s = s.substring(7);
        } else if (s.startsWith("```")) {
            s = s.substring(3);
        }
        if (s.endsWith("```")) {
            s = s.substring(0, s.length() - 3);
        }
        return s.trim();
    }
}
