package com.no_student_left_behind.backend.service;

import java.util.List;

public interface DepartmentScopeService {
    boolean isUserAuthorizedForDepartment(String username, Long departmentId);
    boolean isUserAuthorizedForDepartmentName(String username, String departmentName);
    void validateDepartmentAccess(String username, Long departmentId);
    void validateDepartmentNameAccess(String username, String departmentName);
    void validateAccess(String username, String departmentName);
    List<Long> getUserAuthorizedDepartmentIds(String username);
    List<String> getUserAuthorizedDepartmentNames(String username);
}
