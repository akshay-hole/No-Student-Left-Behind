package com.no_student_left_behind.backend.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.no_student_left_behind.backend.dto.AiCareerRecommendationDto;
import com.no_student_left_behind.backend.dto.AiDiagnosticResponse;
import com.no_student_left_behind.backend.dto.AiQuizQuestionDto;
import com.no_student_left_behind.backend.dto.AiStudyGuideResponse;
import com.no_student_left_behind.backend.dto.StudentCourseMarksDto;
import com.no_student_left_behind.backend.dto.StudentTranscriptDto;
import com.no_student_left_behind.backend.service.AiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiServiceImpl implements AiService {

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20))
            .build();

    private final com.no_student_left_behind.backend.repository.CareerGuidanceRecordRepository careerRecordRepository;
    private final com.no_student_left_behind.backend.repository.StudentProfileRepository studentProfileRepository;

    /** Label used when the LLM is unavailable and guidance is derived by deterministic rules. */
    static final String FALLBACK_MODEL_NAME = "Rule-based fallback (AI unavailable)";
    /** Fallback results are cached briefly only, so the AI is retried soon after an outage. */
    private static final Duration FALLBACK_CACHE_TTL = Duration.ofMinutes(10);

    private record CachedFallback(AiCareerRecommendationDto dto, String fingerprint, java.time.Instant expiresAt) {}

    private final Map<Long, CachedFallback> fallbackCareerCache = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<Long, java.util.concurrent.CompletableFuture<AiCareerRecommendationDto>> inFlightCareerFutures = new java.util.concurrent.ConcurrentHashMap<>();

    @Value("${app.ai.provider:gemini}")
    private String provider;

    @Value("${app.ai.gemini.api-key:}")
    private String geminiApiKey;

    @Value("${app.ai.gemini.model:gemini-flash-lite-latest}")
    private String geminiModel;

    @Value("${app.ai.gemini.base-url:https://generativelanguage.googleapis.com/v1beta/models/}")
    private String geminiBaseUrl;

    @Value("${app.ai.groq.api-key:}")
    private String groqApiKey;

    @Value("${app.ai.groq.model:llama-3.3-70b-versatile}")
    private String groqModel;

    @Value("${app.ai.groq.base-url:https://api.groq.com/openai/v1/chat/completions}")
    private String groqBaseUrl;

    @Override
    public AiDiagnosticResponse diagnoseRootCause(String subjectName, String topicName, String studentWrongAnswer, String questionContext) {
        String prompt = """
            You are an expert engineering academic diagnostic AI.
            A student made an error on an assessment.
            Subject: %s
            Topic: %s
            Question: %s
            Student's Wrong Answer: %s
            
            Diagnose the exact cognitive root cause of their misunderstanding. Identify if there is an unmastered prerequisite foundational subject (e.g. earlier Mathematics or Programming course).
            
            Output strictly valid JSON with this exact schema:
            {
              "rootCauseCategory": "PREREQUISITE_GAP" | "CONCEPTUAL_MISCONCEPTION" | "SYNTAX_VS_LOGIC" | "MATHEMATICAL_FORMULATION",
              "rootCauseSummary": "1-2 sentence precise diagnostic summary explaining why the student made this mistake",
              "prerequisiteSubject": "Foundational prerequisite subject name if applicable or none",
              "severity": "HIGH" | "MEDIUM" | "LOW",
              "recommendedAction": "1 concrete actionable study instruction"
            }
            """.formatted(
                subjectName != null ? subjectName : "Engineering Course",
                topicName != null ? topicName : "Core Topic",
                questionContext != null ? questionContext : "Diagnostic question",
                studentWrongAnswer != null ? studentWrongAnswer : "Incorrect choice"
        );

        try {
            String rawJson = callLlm(prompt);
            if (rawJson != null && !rawJson.isBlank()) {
                AiDiagnosticResponse response = objectMapper.readValue(rawJson, AiDiagnosticResponse.class);
                response.setAiModelUsed(getActiveModelName());
                return response;
            }
        } catch (Exception e) {
            log.warn("AI Diagnostic error, using fallback heuristics: {}", e.getMessage());
        }

        return fallbackDiagnostic(subjectName, topicName);
    }

    @Override
    public AiStudyGuideResponse generateStudyGuide(String subjectName, String topicName) {
        String prompt = """
            You are an elite engineering professor.
            Generate a fast, crystal-clear 5-minute remedial study guide for an engineering student who is struggling with:
            Subject: %s
            Topic: %s
            
            Output strictly valid JSON with this exact schema:
            {
              "topicName": "%s",
              "subjectName": "%s",
              "estimatedMinutes": 5,
              "intuition": "A brilliant intuitive analogy or high-level mental model (2-3 sentences)",
              "keyConcepts": ["Concept point 1", "Concept point 2", "Concept point 3"],
              "codeOrVisualExample": "A clear, clean code snippet, ascii diagram, or mathematical formula",
              "commonPitfalls": ["Common mistake 1", "Common mistake 2"],
              "summary": "1 sentence key takeaway memory aid"
            }
            """.formatted(
                subjectName != null ? subjectName : "Engineering Course",
                topicName != null ? topicName : "Core Topic",
                topicName != null ? topicName : "Core Topic",
                subjectName != null ? subjectName : "Engineering Course"
        );

        try {
            String rawJson = callLlm(prompt);
            if (rawJson != null && !rawJson.isBlank()) {
                AiStudyGuideResponse response = objectMapper.readValue(rawJson, AiStudyGuideResponse.class);
                response.setAiModelUsed(getActiveModelName());
                return response;
            }
        } catch (Exception e) {
            log.warn("AI Study Guide generation error, using fallback heuristics: {}", e.getMessage());
        }

        return fallbackStudyGuide(subjectName, topicName);
    }

    @Override
    public List<AiQuizQuestionDto> generateQuizQuestions(String subjectName, String topicName, int count) {
        int target = count > 0 ? count : 10;
        String prompt = """
            You are a university examination board evaluator for engineering courses.
            Generate %d high-quality multiple choice assessment questions for:
            Subject: %s
            Topic: %s
            
            Each question must test conceptual mastery rather than trivial memorization.
            Output strictly valid JSON with an array named 'questions':
            {
              "questions": [
                {
                  "id": 1,
                  "question": "Clear problem statement question",
                  "options": ["Option A", "Option B", "Option C", "Option D"],
                  "correctIndex": 0,
                  "explanation": "Clear explanation of why this answer is correct",
                  "difficulty": "MEDIUM"
                }
              ]
            }
            Do not include unescaped quotes or raw control characters inside strings.
            """.formatted(
                target,
                subjectName != null ? subjectName : "Engineering Course",
                topicName != null ? topicName : "Core Topic"
        );

        try {
            String rawJson = callLlm(prompt);
            if (rawJson != null && !rawJson.isBlank()) {
                String cleaned = cleanJsonString(rawJson);
                JsonNode root = objectMapper.readTree(cleaned);
                JsonNode questionsNode = root.has("questions") ? root.get("questions") : root;
                if (questionsNode.isArray()) {
                    List<AiQuizQuestionDto> list = objectMapper.convertValue(questionsNode, new TypeReference<List<AiQuizQuestionDto>>() {});
                    if (!list.isEmpty()) {
                        return list;
                    }
                }
            }
        } catch (Exception e) {
            log.warn("AI Quiz question generation error, using fallback heuristics: {}", e.getMessage());
        }

        return fallbackQuizQuestions(subjectName != null ? subjectName : topicName, target);
    }

    @Override
    public AiCareerRecommendationDto generateCareerRecommendation(StudentTranscriptDto transcript, boolean forceRefresh) {
        if (transcript == null) {
            return fallbackCareerRecommendation(null);
        }

        Long studentId = transcript.getStudentProfileId();
        String fingerprint = transcriptFingerprint(transcript);
        if (!forceRefresh && studentId != null) {
            // 1. Persistent cache: AI guidance generated from exactly these academic inputs.
            Optional<AiCareerRecommendationDto> stored = loadStoredGuidance(studentId, fingerprint);
            if (stored.isPresent()) {
                log.info("Returning stored AI Career Guidance for student ID {}", studentId);
                return stored.get();
            }
            // 2. Short-lived cache of a rule-based fallback (avoids hammering a failing AI provider).
            CachedFallback fb = fallbackCareerCache.get(studentId);
            if (fb != null && fb.fingerprint().equals(fingerprint) && fb.expiresAt().isAfter(java.time.Instant.now())) {
                return fb.dto();
            }
            java.util.concurrent.CompletableFuture<AiCareerRecommendationDto> inFlight = inFlightCareerFutures.get(studentId);
            if (inFlight != null && !inFlight.isDone()) {
                log.info("Awaiting in-flight AI Career Guidance synthesis for student ID {}", studentId);
                try {
                    return inFlight.get(45, java.util.concurrent.TimeUnit.SECONDS);
                } catch (Exception e) {
                    log.warn("Wait on in-flight career synthesis interrupted/timed out: {}", e.getMessage());
                }
            }
        }

        java.util.concurrent.CompletableFuture<AiCareerRecommendationDto> future = new java.util.concurrent.CompletableFuture<>();
        if (studentId != null) {
            inFlightCareerFutures.put(studentId, future);
        }

        try {
            AiCareerRecommendationDto result = computeCareerRecommendation(transcript);
            cacheGuidance(studentId, fingerprint, result);
            future.complete(result);
            return result;
        } catch (Exception e) {
            future.completeExceptionally(e);
            AiCareerRecommendationDto fallback = fallbackCareerRecommendation(transcript);
            cacheGuidance(studentId, fingerprint, fallback);
            return fallback;
        } finally {
            if (studentId != null) {
                inFlightCareerFutures.remove(studentId);
            }
        }
    }

    private AiCareerRecommendationDto computeCareerRecommendation(StudentTranscriptDto transcript) {
        Long studentId = transcript.getStudentProfileId();

        // 1. Calculate strictly verified subject-level strengths and gaps (0% hallucination)
        List<String> actualSubjectStrengths = new ArrayList<>();
        List<String> actualSubjectGaps = new ArrayList<>();

        StringBuilder coursesSummary = new StringBuilder();
        if (transcript.getCourses() != null) {
            List<StudentCourseMarksDto> sortedCourses = new ArrayList<>(transcript.getCourses());
            sortedCourses.sort((a, b) -> Double.compare(
                    b.getOverallPercentage() != null ? b.getOverallPercentage() : 0.0,
                    a.getOverallPercentage() != null ? a.getOverallPercentage() : 0.0
            ));

            for (StudentCourseMarksDto c : sortedCourses) {
                double pct = c.getOverallPercentage() != null ? c.getOverallPercentage() : 0.0;
                String grade = c.getGrade() != null ? c.getGrade() : (pct >= 85 ? "O" : (pct >= 75 ? "A+" : (pct >= 65 ? "A" : (pct >= 55 ? "B" : "C"))));
                String status = pct >= 75.0 ? "Strength (Mastery)" : (pct < 70.0 ? "Skill Gap (< 70% Threshold)" : "Satisfactory");
                coursesSummary.append(String.format("- %s (%s): Overall %.1f%%, Grade: %s -> %s\n",
                        c.getSubjectName(),
                        c.getSubjectCode(),
                        pct,
                        grade,
                        status
                ));

                if (pct >= 75.0) {
                    actualSubjectStrengths.add(String.format("%s (%s) with %.1f%% (%s)", c.getSubjectName(), c.getSubjectCode(), pct, grade));
                } else if (pct < 70.0) {
                    actualSubjectGaps.add(String.format("%s (%s) - %.1f%% (< 70%% Subject Skill Gap - 10-Question Remedial Assignment Active)", c.getSubjectName(), c.getSubjectCode(), pct));
                }
            }
        }

        if (actualSubjectStrengths.isEmpty()) {
            actualSubjectStrengths.add("No subject has reached the 75% strength level yet");
        }

        if (actualSubjectGaps.isEmpty()) {
            actualSubjectGaps.add("No Subject-Level Skill Gaps Detected (All enrolled subjects currently meet or exceed the 70.0% benchmark)");
        }

        String gapsPromptText = actualSubjectGaps.get(0).startsWith("No Subject-Level")
                ? "NONE (All subjects score >= 70.0%). The skillGaps array MUST strictly be ['No Subject-Level Skill Gaps Detected (All enrolled subjects currently meet or exceed the 70.0% benchmark)']."
                : String.join("; ", actualSubjectGaps);

        String prompt = """
            You are a senior university academic advisor and career recommendation AI engine.
            Analyze this engineering student's genuine multi-semester academic performance, subject marks, and course grades:
            
            Branch: {BRANCH}
            Current Semester: {SEMESTER} (Year: {YEAR_CODE})
            Current CGPA: {CGPA}
            Academic Standing: {ACADEMIC_STANDING}
            
            Verified Subject Performance & Marks Records:
            {COURSES_SUMMARY}
            
            CRITICAL RULES (ENFORCED BY DEAN):
            1. Formulate a personalized Career Path recommendation and Final Year (BE) course electives roadmap.
            2. Ground your recommendation STRICTLY on the student's actual subject marks and percentages shown above.
            3. Detect skill gaps STRICTLY on the basis of the SUBJECT NAME ONLY where score is below 70.0%.
               The student's pre-computed Subject Skill Gaps are:
               {PRECOMPUTED_GAPS}
               NEVER invent or mention any micro-topics, theoretical sub-areas, or syllabus sub-units (e.g. NEVER mention 'Virtual Memory', 'Paging', '2NF', etc.). Faculty do not track micro-topics.
            4. Recommend 2 to 4 specific Final Year (BE) Course Electives that directly build on their subject strengths.
            
            Output strictly valid JSON with this exact structure:
            {
              "roleTitle": "Accurate career role title (e.g. 'Cloud Infrastructure & Distributed Systems Engineer' or 'AI Systems & Backend Engineer')",
              "matchPercentage": 92,
              "rationale": "Clear 2-3 sentence explanation directly referencing their subject scores and performance patterns.",
              "verifiedStrengths": [
                "Strength 1 referencing high-scoring subject (e.g., 'Relational Database Design & Querying (88% in DBMS)')",
                "Strength 2 referencing high-scoring subject"
              ],
              "skillGaps": [
                "Subject-level gap referencing course with < 70% or 'No Subject-Level Skill Gaps Detected (All enrolled subjects currently meet or exceed the 70.0% benchmark)'"
              ],
              "recommendedElectives": [
                "Elective 1 with BE code (e.g., 'High-Performance Computing & GPU Architecture (BE Elective I)')",
                "Elective 2 with BE code (e.g., 'Cloud Native & Distributed Systems (BE Elective II)')"
              ]
            }
            """
            .replace("{BRANCH}", transcript.getBranch() != null ? transcript.getBranch() : "Engineering")
            .replace("{SEMESTER}", transcript.getCurrentSemester() != null ? transcript.getCurrentSemester().toString() : "N/A")
            .replace("{YEAR_CODE}", transcript.getCurrentYearCode() != null ? transcript.getCurrentYearCode() : "N/A")
            .replace("{CGPA}", transcript.getCurrentCgpa() != null ? String.format("%.2f", transcript.getCurrentCgpa()) : "N/A")
            .replace("{ACADEMIC_STANDING}", transcript.getAcademicStanding() != null ? transcript.getAcademicStanding() : "Good Standing")
            .replace("{COURSES_SUMMARY}", coursesSummary.length() > 0 ? coursesSummary.toString() : "No detailed course marks recorded.")
            .replace("{PRECOMPUTED_GAPS}", gapsPromptText);

        try {
            String rawJson = callLlm(prompt);
            if (rawJson != null && !rawJson.isBlank()) {
                String cleaned = cleanJsonString(rawJson);
                AiCareerRecommendationDto response = objectMapper.readValue(cleaned, AiCareerRecommendationDto.class);
                response.setAiModelUsed(getActiveModelName());

                // Enforce strictly verified subject-level skill gaps (guaranteed 0% micro-topic hallucination)
                response.setSkillGaps(actualSubjectGaps);
                if (response.getVerifiedStrengths() == null || response.getVerifiedStrengths().isEmpty()) {
                    response.setVerifiedStrengths(actualSubjectStrengths);
                }

                return response;
            }
        } catch (Exception e) {
            log.warn("AI Career Guidance generation error, using fallback heuristics: {}", e.getMessage());
        }

        return fallbackCareerRecommendation(transcript);
    }

    @Override
    public List<AiQuizQuestionDto> generateRemedialAssignment(String subjectName, List<com.no_student_left_behind.backend.entity.DiagnosticQuestion> facultyQuestions, int count) {
        int targetCount = count > 0 ? count : 10;
        List<AiQuizQuestionDto> assignmentQuestions = new ArrayList<>();

        // 1. Incorporate questions uploaded by faculty for this subject first
        if (facultyQuestions != null && !facultyQuestions.isEmpty()) {
            for (com.no_student_left_behind.backend.entity.DiagnosticQuestion fq : facultyQuestions) {
                if (assignmentQuestions.size() >= targetCount) break;

                List<String> options = List.of(
                        fq.getOptionA() != null ? fq.getOptionA() : "Option A",
                        fq.getOptionB() != null ? fq.getOptionB() : "Option B",
                        fq.getOptionC() != null ? fq.getOptionC() : "Option C",
                        fq.getOptionD() != null ? fq.getOptionD() : "Option D"
                );

                int correctIdx = 0;
                String co = fq.getCorrectOption() != null ? fq.getCorrectOption().trim().toUpperCase() : "A";
                if ("B".equals(co)) correctIdx = 1;
                else if ("C".equals(co)) correctIdx = 2;
                else if ("D".equals(co)) correctIdx = 3;

                assignmentQuestions.add(AiQuizQuestionDto.builder()
                        .id(assignmentQuestions.size() + 1)
                        .question(fq.getQuestionText())
                        .options(options)
                        .correctIndex(correctIdx)
                        .explanation(fq.getExplanation() != null && !fq.getExplanation().isBlank()
                                ? fq.getExplanation()
                                : "Faculty assessment question from " + subjectName + " question bank")
                        .difficulty(fq.getDifficultyLevel() != null ? fq.getDifficultyLevel() : "MEDIUM")
                        .build());
            }
        }

        // 2. If faculty has uploaded fewer than 10 questions, AI automatically synthesizes the remainder
        int remainingNeeded = targetCount - assignmentQuestions.size();
        if (remainingNeeded > 0) {
            log.info("Faculty pool had {} questions for {}. Generating {} additional questions via AI to complete 10-Question Assignment.",
                    assignmentQuestions.size(), subjectName, remainingNeeded);
            List<AiQuizQuestionDto> generated = generateQuizQuestions(subjectName, "Core Subject Competencies", remainingNeeded);
            for (AiQuizQuestionDto gq : generated) {
                gq.setId(assignmentQuestions.size() + 1);
                assignmentQuestions.add(gq);
                if (assignmentQuestions.size() >= targetCount) break;
            }
        }

        // 3. Guarantee exactly targetCount questions are returned
        if (assignmentQuestions.size() < targetCount) {
            List<AiQuizQuestionDto> extra = fallbackQuizQuestions(subjectName, targetCount - assignmentQuestions.size());
            for (AiQuizQuestionDto eq : extra) {
                eq.setId(assignmentQuestions.size() + 1);
                assignmentQuestions.add(eq);
                if (assignmentQuestions.size() >= targetCount) break;
            }
        }

        return assignmentQuestions;
    }

    private AiCareerRecommendationDto fallbackCareerRecommendation(StudentTranscriptDto transcript) {
        Double cgpa = transcript != null ? transcript.getCurrentCgpa() : null;
        
        List<String> strengths = new ArrayList<>();
        List<String> gaps = new ArrayList<>();

        if (transcript != null && transcript.getCourses() != null) {
            for (StudentCourseMarksDto c : transcript.getCourses()) {
                double pct = c.getOverallPercentage() != null ? c.getOverallPercentage() : 0.0;
                if (pct >= 75.0 && strengths.size() < 4) {
                    strengths.add(c.getSubjectName() + " (" + String.format("%.0f", pct) + "% - Grade " + (c.getGrade() != null ? c.getGrade() : "A") + ")");
                } else if (pct < 70.0 && gaps.size() < 3) {
                    gaps.add(c.getSubjectName() + " (" + String.format("%.0f", pct) + "% - Below 70% Mastery Threshold)");
                }
            }
        }

        boolean hasMarks = transcript != null && transcript.getCourses() != null && !transcript.getCourses().isEmpty();
        if (strengths.isEmpty()) {
            strengths = List.of(hasMarks
                    ? "No subject has reached the 75% strength level yet"
                    : "No recorded subject marks yet");
        }
        if (gaps.isEmpty()) {
            gaps = List.of(hasMarks
                    ? "No Subject-Level Skill Gaps Detected (All enrolled subjects currently meet or exceed the 70.0% benchmark)"
                    : "Not enough recorded marks to identify skill gaps");
        }

        String branch = transcript != null && transcript.getBranch() != null ? transcript.getBranch() : "Engineering";
        String rationale = hasMarks
                ? "AI guidance is temporarily unavailable, so this summary is derived directly from recorded subject marks"
                  + (cgpa != null ? String.format(" (CGPA %.2f)", cgpa) : "")
                  + ". Strengths are subjects at or above 75%; gaps are subjects below 70%. Refresh later for a personalised AI recommendation."
                : "There are not enough recorded marks yet to recommend a career path. Guidance will appear once faculty record assessment results.";

        return AiCareerRecommendationDto.builder()
                .roleTitle(hasMarks ? branch + " - general track (pending AI analysis)" : "Insufficient academic data")
                .matchPercentage(null)
                .rationale(rationale)
                .verifiedStrengths(strengths)
                .skillGaps(gaps)
                .recommendedElectives(List.of())
                .aiModelUsed(FALLBACK_MODEL_NAME)
                .build();
    }

    /** Hash of the academic inputs (no personal identifiers) used to detect stale cached guidance. */
    static String transcriptFingerprint(StudentTranscriptDto t) {
        StringBuilder sb = new StringBuilder();
        sb.append(t.getBranch()).append('|').append(t.getCurrentYearCode()).append('|')
          .append(t.getCurrentSemester()).append('|').append(t.getCurrentCgpa()).append('|')
          .append(t.getAcademicStanding()).append('|');
        if (t.getCourses() != null) {
            t.getCourses().stream()
                    .map(c -> c.getSubjectCode() + ":" + c.getOverallPercentage() + ":" + c.getGrade())
                    .sorted()
                    .forEach(x -> sb.append(x).append(';'));
        }
        try {
            byte[] hash = java.security.MessageDigest.getInstance("SHA-256")
                    .digest(sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(hash);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private Optional<AiCareerRecommendationDto> loadStoredGuidance(Long studentId, String fingerprint) {
        try {
            return careerRecordRepository
                    .findFirstByStudentProfileIdAndTranscriptFingerprintAndRecommendationJsonIsNotNullOrderByUpdatedAtDesc(studentId, fingerprint)
                    .map(r -> {
                        try {
                            return objectMapper.readValue(r.getRecommendationJson(), AiCareerRecommendationDto.class);
                        } catch (Exception e) {
                            log.warn("Stored career guidance {} is unreadable, regenerating: {}", r.getId(), e.getMessage());
                            return null;
                        }
                    });
        } catch (Exception e) {
            log.warn("Could not read stored career guidance for student {}: {}", studentId, e.getMessage());
            return Optional.empty();
        }
    }

    /** AI results are persisted; rule-based fallbacks are only cached briefly in memory. */
    private void cacheGuidance(Long studentId, String fingerprint, AiCareerRecommendationDto dto) {
        if (studentId == null || dto == null) return;
        if (FALLBACK_MODEL_NAME.equals(dto.getAiModelUsed())) {
            fallbackCareerCache.put(studentId, new CachedFallback(dto, fingerprint, java.time.Instant.now().plus(FALLBACK_CACHE_TTL)));
            return;
        }
        fallbackCareerCache.remove(studentId);
        try {
            studentProfileRepository.findById(studentId).ifPresent(profile -> {
                try {
                    careerRecordRepository.save(com.no_student_left_behind.backend.entity.CareerGuidanceRecord.builder()
                            .studentProfile(profile)
                            .targetRole(truncate(dto.getRoleTitle(), 150, "Career recommendation"))
                            .readinessScore(dto.getMatchPercentage() != null ? dto.getMatchPercentage().doubleValue() : 0.0)
                            .primaryStrengths(dto.getVerifiedStrengths() != null ? String.join("; ", dto.getVerifiedStrengths()) : null)
                            .criticalGaps(dto.getSkillGaps() != null ? String.join("; ", dto.getSkillGaps()) : null)
                            .longitudinalSummary(dto.getRationale())
                            .recommendedNextMilestone(dto.getRecommendedElectives() != null && !dto.getRecommendedElectives().isEmpty()
                                    ? dto.getRecommendedElectives().get(0) : null)
                            .recommendationJson(objectMapper.writeValueAsString(dto))
                            .transcriptFingerprint(fingerprint)
                            .aiModelUsed(truncate(dto.getAiModelUsed(), 100, null))
                            .build());
                } catch (Exception e) {
                    log.warn("Could not persist career guidance for student {}: {}", studentId, e.getMessage());
                }
            });
        } catch (Exception e) {
            log.warn("Could not persist career guidance for student {}: {}", studentId, e.getMessage());
        }
    }

    private static String truncate(String value, int max, String fallback) {
        if (value == null || value.isBlank()) return fallback;
        return value.length() <= max ? value : value.substring(0, max);
    }

    private String callLlm(String prompt) throws Exception {
        if ("groq".equalsIgnoreCase(provider) && groqApiKey != null && !groqApiKey.isBlank()) {
            return callGroq(prompt);
        }
        return callGemini(prompt);
    }

    private String callGemini(String prompt) throws Exception {
        String endpoint = geminiBaseUrl + geminiModel + ":generateContent?key=" + geminiApiKey;

        Map<String, Object> payload = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(Map.of("text", prompt)))
                ),
                "generationConfig", Map.of(
                        "response_mime_type", "application/json",
                        "temperature", 0.2
                )
        );

        String requestBody = objectMapper.writeValueAsString(payload);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(35))
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            log.warn("Gemini API call returned status {}: {}", response.statusCode(), response.body());
            throw new RuntimeException("Gemini API error: HTTP " + response.statusCode());
        }

        JsonNode root = objectMapper.readTree(response.body());
        JsonNode candidates = root.path("candidates");
        if (candidates.isArray() && !candidates.isEmpty()) {
            return candidates.get(0).path("content").path("parts").get(0).path("text").asText();
        }

        throw new RuntimeException("Empty response from Gemini API");
    }

    private String callGroq(String prompt) throws Exception {
        Map<String, Object> payload = Map.of(
                "model", groqModel,
                "messages", List.of(
                        Map.of("role", "system", "content", "You are an elite academic diagnostic AI. Always respond with valid JSON."),
                        Map.of("role", "user", "content", prompt)
                ),
                "response_format", Map.of("type", "json_object"),
                "temperature", 0.2
        );

        String requestBody = objectMapper.writeValueAsString(payload);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(groqBaseUrl))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + groqApiKey)
                .timeout(Duration.ofSeconds(8))
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            log.warn("Groq API call returned status {}: {}", response.statusCode(), response.body());
            throw new RuntimeException("Groq API error: HTTP " + response.statusCode());
        }

        JsonNode root = objectMapper.readTree(response.body());
        return root.path("choices").get(0).path("message").path("content").asText();
    }

    private String getActiveModelName() {
        if ("groq".equalsIgnoreCase(provider)) {
            return "Groq (" + groqModel + ")";
        }
        return "Google Gemini (" + geminiModel + ")";
    }

    private AiDiagnosticResponse fallbackDiagnostic(String subject, String topic) {
        return AiDiagnosticResponse.builder()
                .rootCauseCategory("CONCEPTUAL_MISCONCEPTION")
                .rootCauseSummary("The student exhibits confusion between abstraction boundaries and low-level execution logic in " + (topic != null ? topic : "this unit") + ".")
                .prerequisiteSubject("Core Foundations: " + (subject != null ? subject : "Introductory Curriculum"))
                .severity("MEDIUM")
                .recommendedAction("Review fundamental definitions and step through execution traces with concrete input values.")
                .aiModelUsed("Heuristic Fallback Engine")
                .build();
    }

    private AiStudyGuideResponse fallbackStudyGuide(String subject, String topic) {
        return AiStudyGuideResponse.builder()
                .topicName(topic != null ? topic : "Engineering Topic")
                .subjectName(subject != null ? subject : "Engineering Subject")
                .estimatedMinutes(5)
                .intuition("Think of " + (topic != null ? topic : "this concept") + " as a structured pipeline where each component performs an isolated, predictable transformation on input data.")
                .keyConcepts(List.of(
                        "Core Invariant: State must remain consistent across all branch conditions.",
                        "Complexity Factor: Balance memory usage against execution cycles.",
                        "Edge Cases: Always test with empty, minimum, and boundary inputs."
                ))
                .codeOrVisualExample("// Invariant verification pattern\nif (input == null || input.isEmpty()) {\n    return defaultSafeValue;\n}\nprocessPipeline(input);")
                .commonPitfalls(List.of(
                        "Failing to handle null or boundary conditions.",
                        "Confusing spatial storage requirements with runtime temporal bounds."
                ))
                .summary("Focus on identifying the base condition first before analyzing intermediate steps.")
                .aiModelUsed("Heuristic Fallback Engine")
                .build();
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

    private List<AiQuizQuestionDto> fallbackQuizQuestions(String topicOrSubject, int count) {
        int target = count > 0 ? count : 10;
        String s = topicOrSubject != null ? topicOrSubject.toLowerCase() : "";
        List<AiQuizQuestionDto> pool = new ArrayList<>();

        if (s.contains("operat") || s.contains("os") || s.contains("kernel")) {
            pool.add(createQ(1, "What is the primary role of a Translation Lookaside Buffer (TLB)?",
                    List.of("To store disk page frames", "A hardware cache that speeds up virtual-to-physical address translation", "To allocate swap space on NVMe storage", "To coordinate interrupt request queues"),
                    1, "The TLB caches recent virtual-to-physical translations, bypassing costly multi-level page table traversals in RAM."));
            pool.add(createQ(2, "Which condition is NOT strictly required for a deadlock to occur (Coffman conditions)?",
                    List.of("Mutual Exclusion", "Hold and Wait", "Preemption of resources", "Circular Wait"),
                    2, "Deadlocks require NO preemption. If resources can be preempted, deadlock cycles can be broken."));
            pool.add(createQ(3, "In demand paging, what happens when a process references a page not present in physical RAM?",
                    List.of("The kernel halts the entire CPU", "A Page Fault interrupt trap is generated", "The process is immediately terminated with SIGSEGV", "The TLB is permanently disabled"),
                    1, "The hardware page table unit detects the valid bit is 0, raising a page fault trap so the OS page-fault handler can bring the frame in from disk."));
            pool.add(createQ(4, "Which CPU scheduling algorithm minimizes average waiting time for a stationary workload?",
                    List.of("First-Come, First-Served (FCFS)", "Round Robin (RR)", "Shortest Job First (SJF)", "Priority Scheduling without Aging"),
                    2, "SJF is provably optimal for minimizing average waiting time for a static set of jobs."));
            pool.add(createQ(5, "What hardware feature prevents user-mode processes from executing privileged CPU instructions?",
                    List.of("Instruction cache", "Dual-mode execution (User mode vs Kernel mode bit)", "Bus arbitration", "Direct Memory Access (DMA)"),
                    1, "CPUs maintain a mode bit (Ring 0 vs Ring 3) to prevent unprivileged code from modifying kernel registers or I/O ports."));
            pool.add(createQ(6, "What is Belady's Anomaly in operating systems?",
                    List.of("LRU page replacement performing worse with larger cache", "Allocating more page frames causing more page faults in FIFO", "A deadlock occurring with only one process", "Thrashing caused by multi-threading"),
                    1, "FIFO page replacement can produce more page faults when allocated additional page frames, known as Belady's anomaly."));
            pool.add(createQ(7, "Which IPC mechanism provides the lowest latency inter-process communication on Linux/UNIX?",
                    List.of("UNIX Domain Sockets", "Named Pipes (FIFOs)", "Shared Memory (shmget / mmap)", "Standard message queues"),
                    2, "Shared memory avoids kernel memory copying; once mapped, processes read/write directly at RAM speeds."));
            pool.add(createQ(8, "Why does a CPU context switch incur measurable computational overhead?",
                    List.of("Because it powers down unused cores", "Saving/restoring register state and flushing TLB / CPU caches", "Recompiling binary bytecode", "Formatting swap partitions"),
                    1, "Context switching requires saving PCB state, reloading CPU registers, and incurs cache/TLB misses."));
            pool.add(createQ(9, "What is the primary difference between a process and a kernel thread?",
                    List.of("Threads have independent address spaces", "Threads within the same process share virtual memory and file descriptors", "Processes share stack frames", "Threads cannot be preempted"),
                    1, "Threads share the text, data, and heap segments of their parent process while retaining their own stack and register state."));
            pool.add(createQ(10, "In inode-based file systems (e.g., ext4), how are extremely large files addressed beyond direct blocks?",
                    List.of("Single, Double, and Triple indirect pointer blocks", "Contiguous allocation only", "Distributed hash rings", "Linear FAT scanning"),
                    0, "Inodes use indirect pointers pointing to blocks of data block pointers to support multi-gigabyte/terabyte files."));
        } else if (s.contains("network")) {
            pool.add(createQ(1, "Which protocol operates at the Transport Layer to guarantee ordered, reliable byte streams?",
                    List.of("UDP", "TCP", "IP", "ICMP"),
                    1, "TCP provides end-to-end reliable, sequenced, flow-controlled byte streams."));
            pool.add(createQ(2, "In IPv4 subnetting, how many usable host addresses exist in a /28 subnet?",
                    List.of("16", "14", "30", "12"),
                    1, "A /28 subnet has 2^(32-28) = 16 total IPs, minus network address and broadcast address = 14 usable hosts."));
            pool.add(createQ(3, "What problem does the TCP Slow Start mechanism solve?",
                    List.of("Determining initial link bandwidth without causing immediate packet collapse", "Encrypting header bytes", "Resolving DNS names", "Routing across AS boundaries"),
                    0, "Slow start doubles congestion window (cwnd) exponentially per RTT to probe capacity before transitioning to congestion avoidance."));
            pool.add(createQ(4, "Which protocol resolves a known IP address to a physical Layer-2 MAC address?",
                    List.of("DNS", "DHCP", "ARP", "BGP"),
                    2, "Address Resolution Protocol (ARP) broadcasts to discover the MAC address mapped to a local IP."));
            pool.add(createQ(5, "In DNS lookup, which server provides the definitive record for a domain?",
                    List.of("Recursive Resolver", "Root Nameserver", "TLD Nameserver", "Authoritative Nameserver"),
                    3, "The authoritative nameserver holds the actual DNS records (A, CNAME, MX) for that domain."));
            pool.add(createQ(6, "What prevents routing loops in the Distance Vector routing algorithm?",
                    List.of("Split Horizon and Poison Reverse", "Dijkstra SPF calculations", "TCP ACK timers", "Three-way handshakes"),
                    0, "Split horizon with poison reverse prevents count-to-infinity routing loops."));
            pool.add(createQ(7, "Which layer of the OSI model does a modern TLS/HTTPS handshake establish security for?",
                    List.of("Data Link Layer", "Network Layer", "Transport / Session Layer", "Physical Layer"),
                    2, "TLS encrypts application payload above Transport (TCP layer 4)."));
            pool.add(createQ(8, "Why does HTTP/2 introduce binary framing and multiplexing over a single TCP connection?",
                    List.of("To eliminate Head-of-Line (HoL) blocking at the HTTP application layer", "To avoid IP fragmentation", "To replace TLS encryption", "To eliminate DNS lookups"),
                    0, "Multiplexing allows concurrent requests/responses over one TCP pipe without waiting for earlier HTTP responses."));
            pool.add(createQ(9, "What is the primary function of NAT (Network Address Translation)?",
                    List.of("Mapping private RFC 1918 IPv4 addresses to a public routable IPv4 address", "Encrypting Ethernet frames", "Speeding up CPU interrupts", "Compressing HTTP payloads"),
                    0, "NAT conserves IPv4 addresses by translating private local subnet IPs to a public IP."));
            pool.add(createQ(10, "In sliding window flow control, what controls the sender's transmission rate?",
                    List.of("The receiver's advertised window (rwnd)", "The DNS TTL", "The physical wire gauge", "The frame checksum"),
                    0, "The receiver advertises rwnd in TCP headers to prevent the sender from overrunning its buffer."));
        } else if (s.contains("database") || s.contains("dbms") || s.contains("sql")) {
            pool.add(createQ(1, "Which normal form eliminates partial functional dependencies on candidate keys?",
                    List.of("First Normal Form (1NF)", "Second Normal Form (2NF)", "Third Normal Form (3NF)", "Boyce-Codd Normal Form (BCNF)"),
                    1, "2NF requires 1NF and no non-prime attribute partially dependent on any candidate key."));
            pool.add(createQ(2, "What property ensures that all transaction operations execute completely or none at all?",
                    List.of("Atomicity", "Consistency", "Isolation", "Durability"),
                    0, "Atomicity guarantees the all-or-nothing execution invariant of database transactions."));
            pool.add(createQ(3, "Why are B+ Trees preferred over Binary Search Trees for disk-based database indexes?",
                    List.of("B+ Trees have high fan-out, minimizing expensive disk block I/O operations", "B+ Trees consume zero memory", "BSTs do not support sorted data", "B+ Trees prevent SQL injection"),
                    0, "High fan-out in B+ trees reduces tree height to 3-4 levels, requiring very few disk page reads."));
            pool.add(createQ(4, "In SQL isolation levels, which level prevents Phantom Reads?",
                    List.of("Read Uncommitted", "Read Committed", "Repeatable Read", "Serializable"),
                    3, "Serializable isolation (via range locks or SSI) prevents phantom rows from appearing in repeated range queries."));
            pool.add(createQ(5, "If relation R has functional dependency X -> Y, what condition must hold for BCNF?",
                    List.of("X must be a superkey of R", "Y must be a prime attribute", "X must be indexed", "Y must not contain NULLs"),
                    0, "BCNF strictly requires that for every non-trivial dependency X -> Y, X must be a superkey."));
            pool.add(createQ(6, "What is the role of Write-Ahead Logging (WAL) in database crash recovery?",
                    List.of("Ensuring redo/undo log records reach non-volatile storage before dirty data pages are flushed", "Encrypting database tables", "Formatting database disk sectors", "Validating foreign keys"),
                    0, "WAL ensures that changes are safely written to log disk before pages are modified in table storage."));
            pool.add(createQ(7, "Which join algorithm is most efficient when joining two very large tables that are already sorted on the join key?",
                    List.of("Nested Loop Join", "Merge Join (Sort-Merge)", "Hash Join", "Cartesian Product"),
                    1, "Merge join scans both inputs in linear O(M + N) time when both datasets are pre-sorted on the join attribute."));
            pool.add(createQ(8, "What does a database Clustered Index determine?",
                    List.of("The physical on-disk storage ordering of table rows", "The order of database users", "The encryption cipher", "The frequency of backups"),
                    0, "A clustered index sorts and stores data rows in the table based on their key values."));
            pool.add(createQ(9, "What anomaly occurs when two transactions read and update the same data concurrently, overwriting each other?",
                    List.of("Dirty Read", "Lost Update", "Non-repeatable Read", "Deadlock"),
                    1, "Lost update occurs when transaction B commits an update based on stale data read before transaction A committed."));
            pool.add(createQ(10, "In relational algebra, which operator filters rows based on a given predicate?",
                    List.of("Projection (π)", "Selection (σ)", "Cross Product (×)", "Natural Join (⋈)"),
                    1, "Selection (σ) selects tuples that satisfy the specified comparison condition."));
        } else {
            // Data Structures & Algorithms & General Systems Engineering
            pool.add(createQ(1, "What is the worst-case time complexity of QuickSort when using naive pivot selection?",
                    List.of("O(N log N)", "O(N)", "O(N^2)", "O(log N)"),
                    2, "Unbalanced partitions on already sorted arrays yield O(N^2) worst case without randomized or median-of-three pivots."));
            pool.add(createQ(2, "Which data structure guarantees O(log N) worst-case time complexity for search, insert, and delete?",
                    List.of("Binary Search Tree (unbalanced)", "Red-Black Tree / AVL Tree", "Hash Table with separate chaining", "Singly Linked List"),
                    1, "Self-balancing binary search trees enforce height invariants to guarantee O(log N) operations."));
            pool.add(createQ(3, "In graph theory, which algorithm computes single-source shortest paths on graphs with non-negative edge weights?",
                    List.of("Bellman-Ford", "Dijkstra's Algorithm", "Floyd-Warshall", "Kruskal's Algorithm"),
                    1, "Dijkstra's algorithm with a min-priority queue computes shortest paths in O((V + E) log V)."));
            pool.add(createQ(4, "What is the time complexity of building a Binary Heap from an arbitrary array of N elements?",
                    List.of("O(N log N)", "O(N)", "O(N^2)", "O(1)"),
                    1, "Bottom-up heapify runs in linear O(N) time due to the converging sum of node heights."));
            pool.add(createQ(5, "Which algorithmic technique is optimal for solving the 0/1 Knapsack Problem?",
                    List.of("Greedy approach", "Dynamic Programming", "Divide and Conquer", "Linear Sieve"),
                    1, "0/1 Knapsack exhibits optimal substructure and overlapping subproblems, requiring dynamic programming."));
            pool.add(createQ(6, "What is the amortized time complexity of inserting an element into a dynamic array (e.g., ArrayList)?",
                    List.of("O(1)", "O(N)", "O(log N)", "O(N^2)"),
                    0, "Doubling capacity on resize spreads the cost over N insertions, giving O(1) amortized insertion."));
            pool.add(createQ(7, "Which graph traversal uses a FIFO queue to discover nodes level-by-level?",
                    List.of("Depth-First Search (DFS)", "Breadth-First Search (BFS)", "Topological Sort", "Tarjan's SCC"),
                    1, "BFS uses a FIFO queue to explore vertices in order of increasing distance from root."));
            pool.add(createQ(8, "In hash tables, how does Robin Hood hashing improve linear probing performance?",
                    List.of("By reducing variance in probe sequence lengths", "By using cryptographic hashing", "By creating infinite buckets", "By sorting keys in reverse"),
                    0, "Robin Hood hashing steals from the rich (short probe count) to give to the poor, minimizing maximum probe length."));
            pool.add(createQ(9, "What data structure efficiently checks membership and set unions in Disjoint-Set algorithms (Kruskal's)?",
                    List.of("Union-Find with Path Compression and Rank", "Skip List", "Trie", "Suffix Automaton"),
                    0, "Union-Find with path compression achieves nearly constant amortized inverse Ackermann α(N) time."));
            pool.add(createQ(10, "Which string searching algorithm precomputes a prefix failure table to achieve O(N + M) search?",
                    List.of("Knuth-Morris-Pratt (KMP)", "Boyer-Moore", "Naive string search", "Rabin-Karp with rolling hash"),
                    0, "KMP uses the longest prefix-suffix (LPS) table to bypass redundant character comparisons."));
        }

        List<AiQuizQuestionDto> result = new ArrayList<>();
        for (int i = 0; i < Math.min(target, pool.size()); i++) {
            AiQuizQuestionDto q = pool.get(i);
            q.setId(i + 1);
            result.add(q);
        }
        return result;
    }

    private AiQuizQuestionDto createQ(int id, String text, List<String> opts, int correct, String explanation) {
        return AiQuizQuestionDto.builder()
                .id(id)
                .question(text)
                .options(opts)
                .correctIndex(correct)
                .explanation(explanation)
                .difficulty("MEDIUM")
                .build();
    }
}

