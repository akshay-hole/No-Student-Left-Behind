package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.AiCareerRecommendationDto;
import com.no_student_left_behind.backend.dto.AiDiagnosticResponse;
import com.no_student_left_behind.backend.dto.AiQuizQuestionDto;
import com.no_student_left_behind.backend.dto.AiStudyGuideResponse;
import com.no_student_left_behind.backend.dto.StudentTranscriptDto;
import com.no_student_left_behind.backend.entity.DiagnosticQuestion;

import java.util.List;

public interface AiService {
    AiDiagnosticResponse diagnoseRootCause(String subjectName, String topicName, String studentWrongAnswer, String questionContext);
    AiStudyGuideResponse generateStudyGuide(String subjectName, String topicName);
    List<AiQuizQuestionDto> generateQuizQuestions(String subjectName, String topicName, int count);
    AiCareerRecommendationDto generateCareerRecommendation(StudentTranscriptDto transcript, boolean forceRefresh);
    List<AiQuizQuestionDto> generateRemedialAssignment(String subjectName, List<DiagnosticQuestion> facultyQuestions, int count);
    record PracticeDraft(String title, String instructions, boolean generated, String aiModelUsed) {}
    PracticeDraft draftPractice(String subject, String topic, double latest, int consecutiveLows, double target);
}
