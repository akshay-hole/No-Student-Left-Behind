import os
import re
import json

ROOT = os.path.abspath(".")

def scan_files():
    backend_files = []
    frontend_files = []
    
    for r, d, f in os.walk(os.path.join(ROOT, "backend", "src")):
        for file in f:
            if file.endswith(".java"):
                backend_files.append(os.path.join(r, file))
                
    for r, d, f in os.walk(os.path.join(ROOT, "frontend", "src")):
        for file in f:
            if file.endswith(".ts") or file.endswith(".tsx"):
                frontend_files.append(os.path.join(r, file))
                
    return backend_files, frontend_files

backend_files, frontend_files = scan_files()
print(f"Discovered {len(backend_files)} Java files and {len(frontend_files)} TS/TSX files.")

findings = []

def add_finding(category, file_path, line_no, code_snippet, classification, description, recommendation):
    rel_path = os.path.relpath(file_path, ROOT)
    findings.append({
        "category": category,
        "file": rel_path,
        "line": line_no,
        "snippet": code_snippet.strip()[:150],
        "classification": classification,
        "description": description,
        "recommendation": recommendation
    })

# Patterns to scan
for fpath in backend_files:
    # Skip test files and DataInitializer (seed files) for business logic checks, but analyze them separately
    is_test = "src\\test" in fpath or "src/test" in fpath
    is_seed = "DataInitializer" in fpath or "DemoDataSeeder" in fpath
    
    with open(fpath, "r", encoding="utf-8", errors="ignore") as f:
        lines = f.readlines()
        
    for i, line in enumerate(lines):
        line_num = i + 1
        
        # Check for hardcoded faculty name in non-seed/non-test
        if not is_seed and not is_test:
            if re.search(r'"Dr\.\s+[A-Z][a-z]+|"Prof\.\s+[A-Z][a-z]+', line):
                add_finding("faculty_identity", fpath, line_num, line, "Unresolved hardcoded business data",
                            "Hardcoded faculty name string in service/controller",
                            "Retrieve faculty identity from FacultyProfile repository or authenticated principal.")
                            
            # Check for hardcoded student identity defaults
            if re.search(r'"23CS1009"|"Ananya Sharma"|"ananya"', line) and "StudentSecurity" not in fpath:
                add_finding("student_identity", fpath, line_num, line, "Unresolved hardcoded business data",
                            "Hardcoded student username or roll number in service",
                            "Bind identity strictly to SecurityContext or caller studentProfileId.")
                            
            # Check for hardcoded exam arrays
            if re.search(r'String\[\]\s+examTypes\s*=|List\.of\("UT1"|"IN_SEM",\s*"UNIT_TEST', line):
                add_finding("exam_arrays", fpath, line_num, line, "Unresolved hardcoded business data",
                            "Fixed exam types list instead of dynamic AssessmentScheme query",
                            "Query assessmentComponentRepository by subject or scheme.")

            # Check for hardcoded 25.0 max marks or default CGPA
            if re.search(r'Double\s+maxMarks\s*=\s*25\.0|defaultMaxMarks\s*=\s*25\.0', line):
                add_finding("marks_fallbacks", fpath, line_num, line, "Unresolved hardcoded business data",
                            "Arbitrary 25.0 max marks default",
                            "Retrieve maxMarks from AssessmentComponent or return null/NOT_CONFIGURED.")

            # Check for read operations saving records
            if "get" in os.path.basename(fpath).lower() or "read" in os.path.basename(fpath).lower():
                if "repository.save(" in line or ".save(" in line:
                    add_finding("read_mutation", fpath, line_num, line, "Unresolved hardcoded business data",
                                "Repository save mutation inside read method",
                                "Ensure read methods are readOnly=true and do not mutate database.")

for fpath in frontend_files:
    is_test = "test" in fpath or "spec" in fpath
    with open(fpath, "r", encoding="utf-8", errors="ignore") as f:
        lines = f.readlines()
        
    for i, line in enumerate(lines):
        line_num = i + 1
        # Check for fallback marks or attendance in frontend
        if re.search(r'attendancePercentage\s*\|\|\s*85|\|\|\s*\'85%\'', line):
            add_finding("attendance_fallback", fpath, line_num, line, "Unresolved hardcoded business data",
                        "Fallback attendance of 85%",
                        "Display em dash ('—') for missing attendance.")
                        
        if re.search(r'currentYearCode\s*\|\|\s*\'TE\'|semester\s*\|\|\s*5', line):
            add_finding("student_defaults", fpath, line_num, line, "Unresolved hardcoded business data",
                        "Hardcoded TE or Semester 5 fallback",
                        "Display unassigned or placeholder when student year/semester is missing.")

        if re.search(r'division\s*\|\|\s*\'A\'|division\s*\|\|\s*\'Div A\'', line):
            add_finding("division_defaults", fpath, line_num, line, "Unresolved hardcoded business data",
                        "Hardcoded Div A fallback",
                        "Display '—' when division is unrecorded.")

        if "api.ts" in fpath and re.search(r'return\s*\{\s*success:\s*true\s*\}', line):
            add_finding("fake_success", fpath, line_num, line, "Unresolved hardcoded business data",
                        "Swallowed API failure returning fake success",
                        "Propagate error or return explicit failure status.")

print(f"Total findings flagged: {len(findings)}")
for f in findings:
    print(f"[{f['category']}] {f['file']}:{f['line']} -> {f['snippet']}")

