package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.DemoSeedResultDto;

public interface DemoDataSeederService {
    DemoSeedResultDto previewDemoSeed();
    DemoSeedResultDto executeDemoSeed(boolean dryRun);
    DemoSeedResultDto verifyDemoSeedData();
}

