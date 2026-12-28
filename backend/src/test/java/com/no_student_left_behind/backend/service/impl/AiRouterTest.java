package com.no_student_left_behind.backend.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.no_student_left_behind.backend.dto.AiQuizQuestionDto;
import com.no_student_left_behind.backend.dto.StudentCourseMarksDto;
import com.no_student_left_behind.backend.dto.StudentTranscriptDto;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.util.ReflectionTestUtils.setField;

class AiRouterTest {
    private static final String CAREER = """
            {"roleTitle":"Engineer","rationale":"Strong coursework","aiModelUsed":"untrusted"}
            """;
    private static final String GUIDE = """
            {"intuition":"A queue works like a line.","keyConcepts":["FIFO"]}
            """;
    private static final String QUIZ = """
            {"questions":[{"question":"Which is first?","options":["A","B","C","D"],"correctIndex":0}]}
            """;
    private static final String PRACTICE = """
            {"title":"Scheduling","instructions":"Draw a timeline with three processes and explain each switch."}
            """;
    private final ObjectMapper mapper = new ObjectMapper();
    private final AiRouter router = new AiRouter(mapper);
    private final AiServiceImpl ai = new AiServiceImpl(mapper, router, null, null);
    private final List<String> calls = new CopyOnWriteArrayList<>();
    private final List<String> prompts = new CopyOnWriteArrayList<>();
    private HttpServer server;
    private volatile int geminiStatus = 200;
    private volatile int groqStatus = 200;
    private volatile String gemini = CAREER;
    private volatile String groq = GUIDE;

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", ex -> {
            var request = mapper.readTree(ex.getRequestBody());
            boolean google = ex.getRequestURI().getPath().startsWith("/gemini/");
            var headers = ex.getRequestHeaders();
            boolean authorized = google
                    ? "google-test".equals(headers.getFirst("x-goog-api-key")) && !headers.containsKey("Authorization")
                    : "Bearer groq-test".equals(headers.getFirst("Authorization")) && !headers.containsKey("x-goog-api-key");
            calls.add(authorized ? (google ? "gemini" : "groq") : "wrong credentials");
            prompts.add(request.at(google ? "/contents/0/parts/0/text" : "/messages/1/content").asText());
            byte[] body = mapper.writeValueAsBytes(google
                    ? Map.of("candidates", List.of(Map.of("content", Map.of("parts", List.of(Map.of("text", gemini))))))
                    : Map.of("choices", List.of(Map.of("message", Map.of("content", groq)))));
            ex.sendResponseHeaders(google ? geminiStatus : groqStatus, body.length);
            try (var out = ex.getResponseBody()) { out.write(body); }
        });
        server.start();
        String url = "http://127.0.0.1:" + server.getAddress().getPort();
        setField(router, "geminiBaseUrl", url + "/gemini/");
        setField(router, "geminiApiKey", "google-test");
        setField(router, "geminiModel", "g1");
        setField(router, "groqBaseUrl", url + "/groq");
        setField(router, "groqApiKey", "groq-test");
        setField(router, "groqModel", "q1");
    }

    @AfterEach
    void stop() { server.stop(0); }

    private String careerModel() {
        var course = StudentCourseMarksDto.builder().subjectName("Networks").subjectCode("N")
                .semesterNumber(2).overallPercentage(80d).build();
        var transcript = StudentTranscriptDto.builder().studentName("Private Name").rollNumber("Private ID")
                .courses(List.of(course)).build();
        return ai.generateCareerRecommendation(transcript, true).getAiModelUsed();
    }

    @Test
    void eachFeatureUsesOnlyItsPreferredProviderOnSuccess() {
        assertEquals("Google Gemini (g1)", careerModel());
        gemini = """
                {"rootCauseCategory":"PREREQUISITE_GAP","severity":"HIGH",
                 "rootCauseSummary":"Missing prerequisite","recommendedAction":"Review the notes"}
                """;
        assertEquals("Google Gemini (g1)", ai.diagnoseRootCause("Math", "Fractions", "2/5", "Add").getAiModelUsed());
        assertEquals("Groq (q1)", ai.generateStudyGuide("OS", "Queues").getAiModelUsed());
        groq = QUIZ;
        var quiz = ai.generateRemedialAssignment("OS", List.of(), 1);
        assertEquals("Groq (q1)", quiz.getFirst().getAiModelUsed());
        assertEquals(AiQuizQuestionDto.SOURCE_AI, quiz.getFirst().getSource());
        groq = PRACTICE;
        assertEquals("Groq (q1)", ai.draftPractice("OS", "Scheduling", 35, 2, 70).aiModelUsed());
        assertEquals(List.of("gemini", "gemini", "groq", "groq", "groq"), calls);
    }

    @Test
    void unavailableGeminiUsesGroqWithTheSameDeidentifiedPrompt() {
        geminiStatus = 503;
        groq = CAREER;
        assertEquals("Groq (q1)", careerModel());
        assertEquals(List.of("gemini", "groq"), calls);
        assertEquals(prompts.getFirst(), prompts.getLast());
        assertTrue(prompts.getFirst().contains("Networks"));
        assertFalse(prompts.getFirst().contains("Private"));
    }

    @Test
    void rateLimitedGroqUsesGemini() {
        groqStatus = 429;
        gemini = PRACTICE;
        var draft = ai.draftPractice("OS", "Scheduling", 35, 2, 70);
        assertTrue(draft.generated());
        assertEquals("Google Gemini (g1)", draft.aiModelUsed());
        assertEquals(List.of("groq", "gemini"), calls);
    }

    @Test
    void malformedOrSemanticallyInvalidSuccessTriesBackup() {
        groq = "bad json";
        gemini = GUIDE;
        assertEquals("Google Gemini (g1)", ai.generateStudyGuide("OS", "Queues").getAiModelUsed());
        groq = QUIZ.replace("correctIndex\":0", "correctIndex\":9");
        gemini = QUIZ;
        assertEquals("Google Gemini (g1)", ai.generateQuizQuestions("OS", "Queues", 1).getFirst().getAiModelUsed());
        assertEquals(List.of("groq", "gemini", "groq", "gemini"), calls);
    }

    @Test
    void bothProvidersFailOnceThenUseLocalFallback() {
        groq = "{}";
        geminiStatus = 500;
        var draft = ai.draftPractice("OS", "Scheduling", 35, 2, 70);
        assertFalse(draft.generated());
        assertNull(draft.aiModelUsed());
        assertEquals(List.of("groq", "gemini"), calls);
    }

    @Test
    void missingKeysAreSkippedAndOfflineModeMakesNoCalls() {
        setField(router, "geminiApiKey", " ");
        groq = CAREER;
        assertEquals("Groq (q1)", careerModel());
        setField(router, "groqApiKey", "");
        assertEquals(AiServiceImpl.FALLBACK_MODEL_NAME, careerModel());
        assertEquals(AiQuizQuestionDto.SOURCE_BUILT_IN_BANK,
                ai.generateQuizQuestions("OS", "Queues", 1).getFirst().getSource());
        assertEquals(List.of("groq"), calls);
    }

    @Test
    void singleProviderModeDoesNotSendPromptsToOtherProvider() {
        setField(router, "mode", "gemini");
        gemini = GUIDE;
        assertEquals("Google Gemini (g1)", ai.generateStudyGuide("OS", "Queues").getAiModelUsed());
        geminiStatus = 503;
        assertEquals(AiServiceImpl.FALLBACK_MODEL_NAME, careerModel());
        assertEquals(List.of("gemini", "gemini"), calls);
    }
}
