package com.no_student_left_behind.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** Outcome of a bulk student import (or its dry run). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentImportResult {
    private boolean dryRun;
    private int totalRows;
    private int validRows;
    private int errorRows;
    private int imported;
    /** Problems with the file as a whole (missing columns, too many rows...). */
    private List<String> fileErrors;
    private List<Row> rows;
    /** Only after a real import: the one-time temporary passwords. Never stored or logged. */
    private List<Credential> credentials;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Row {
        private int line;
        private String name;
        private String email;
        private String rollNumber;
        private String department;
        private String yearCode;
        private Integer semester;
        private String division;
        private String username;
        private List<String> errors;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Credential {
        private String rollNumber;
        private String name;
        private String email;
        private String username;
        private String temporaryPassword;
    }
}
