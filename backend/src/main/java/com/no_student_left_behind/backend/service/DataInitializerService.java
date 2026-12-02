package com.no_student_left_behind.backend.service;

public interface DataInitializerService {
    void initializeData();
    void resetAndSeedAllData();
    void seedStudentExamScores(String username);
    void seedHistoricalExamScoresIfEmpty();
}
