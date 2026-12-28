package com.no_student_left_behind.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.no_student_left_behind.backend.service.impl.AiServiceImpl;
import com.no_student_left_behind.backend.service.impl.AiRouter;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class PracticeDraftTest {
    @Test
    void providerReceivesTopicContextAndInvalidOutputFallsBack() throws Exception {
        var mapper = new ObjectMapper();
        var router = new AiRouter(mapper);
        var service = new AiServiceImpl(mapper, router, null, null);
        var request = new AtomicReference<String>();
        var output = new AtomicReference<>(mapper.writeValueAsString(Map.of("title", "Trace the queue",
                "instructions", "Draw a timeline with three processes and explain each switch.")));
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            request.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = mapper.writeValueAsBytes(Map.of("candidates", List.of(Map.of("content",
                    Map.of("parts", List.of(Map.of("text", output.get())))))));
            exchange.sendResponseHeaders(200, body.length);
            try (var stream = exchange.getResponseBody()) { stream.write(body); }
        });
        server.start();
        try {
            ReflectionTestUtils.setField(router, "geminiBaseUrl", "http://127.0.0.1:" + server.getAddress().getPort() + "/");
            ReflectionTestUtils.setField(router, "geminiModel", "test");
            ReflectionTestUtils.setField(router, "geminiApiKey", "test");
            ReflectionTestUtils.setField(router, "requestTimeoutSeconds", 5);
            var draft = service.draftPractice("OS", "Scheduling", 25, 3, 75);
            assertTrue(draft.generated());
            assertEquals("Trace the queue", draft.title());
            assertTrue(request.get().contains("Scheduling"));
            assertTrue(request.get().contains("consecutive low results 3"));
            output.set("{}");
            var fallback = service.draftPractice("OS", "Scheduling", 25, 3, 75);
            assertFalse(fallback.generated());
            assertTrue(fallback.instructions().contains("Scheduling"));
        } finally {
            server.stop(0);
        }
    }
}
