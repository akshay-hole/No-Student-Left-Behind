package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.QuestionBankRequest;
import com.no_student_left_behind.backend.entity.DiagnosticQuestion;
import com.no_student_left_behind.backend.entity.DiagnosticQuiz;
import com.no_student_left_behind.backend.entity.FacultyProfile;
import com.no_student_left_behind.backend.entity.FacultySubjectAssignment;
import com.no_student_left_behind.backend.entity.Subject;
import com.no_student_left_behind.backend.entity.SyllabusTopic;
import com.no_student_left_behind.backend.repository.DiagnosticQuestionRepository;
import com.no_student_left_behind.backend.repository.DiagnosticQuizRepository;
import com.no_student_left_behind.backend.repository.FacultyProfileRepository;
import com.no_student_left_behind.backend.repository.FacultySubjectAssignmentRepository;
import com.no_student_left_behind.backend.repository.SubjectRepository;
import com.no_student_left_behind.backend.repository.SyllabusTopicRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Faculty / admin question bank (FR-ADM-06). Questions belong to a subject's diagnostic quiz and
 * one of its syllabus topics. They feed diagnostic tests and remedial re-assessments; topics with
 * no bank questions fall back to AI-generated questions.
 *
 * Scope: ADMIN all subjects; DEPT_ADMIN subjects of their departments; FACULTY the subjects they
 * are allocated to teach (or, with no allocation yet, their department's subjects).
 */
@Service
@RequiredArgsConstructor
public class QuestionBankService {

    private final DiagnosticQuestionRepository questionRepository;
    private final DiagnosticQuizRepository quizRepository;
    private final SubjectRepository subjectRepository;
    private final SyllabusTopicRepository topicRepository;
    private final FacultyProfileRepository facultyProfileRepository;
    private final FacultySubjectAssignmentRepository assignmentRepository;
    private final DepartmentScopeService departmentScopeService;
    private final AuditLogService auditLogService;

    record Actor(String username, boolean admin, boolean deptAdmin, FacultyProfile faculty) {}

    private Actor actor(UserDetails userDetails) {
        if (userDetails == null) throw new AccessDeniedException("Authentication required.");
        Set<String> roles = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).collect(Collectors.toSet());
        boolean admin = roles.contains("ROLE_ADMIN");
        boolean deptAdmin = roles.contains("ROLE_DEPT_ADMIN");
        FacultyProfile faculty = facultyProfileRepository.findByUserUsername(userDetails.getUsername()).orElse(null);
        if (!admin && !deptAdmin && (!roles.contains("ROLE_FACULTY") || faculty == null)) {
            throw new AccessDeniedException("Only faculty and administrators can manage the question bank.");
        }
        return new Actor(userDetails.getUsername(), admin, deptAdmin, faculty);
    }

    private List<Subject> manageableSubjects(Actor a) {
        List<Subject> subjects;
        if (a.admin()) {
            subjects = subjectRepository.findAll();
        } else if (a.deptAdmin()) {
            subjects = departmentScopeService.getUserAuthorizedDepartmentNames(a.username()).stream()
                    .flatMap(d -> subjectRepository.findByDepartment(d).stream()).toList();
        } else {
            List<Subject> allocated = assignmentRepository.findByFacultyProfileId(a.faculty().getId()).stream()
                    .filter(x -> !Boolean.FALSE.equals(x.getIsActive()) && x.getSubject() != null)
                    .map(FacultySubjectAssignment::getSubject)
                    .toList();
            subjects = !allocated.isEmpty() || a.faculty().getDepartment() == null
                    ? allocated
                    : subjectRepository.findByDepartment(a.faculty().getDepartment());
        }
        Map<Long, Subject> unique = new LinkedHashMap<>();
        for (Subject s : subjects) {
            if (Boolean.FALSE.equals(s.getIsActive()) || "ARCHIVED".equalsIgnoreCase(s.getStatus())) continue;
            unique.putIfAbsent(s.getId(), s);
        }
        return unique.values().stream()
                .sorted(Comparator.comparing((Subject s) -> s.getCode() == null ? "" : s.getCode()))
                .toList();
    }

    private Subject requireSubject(Actor a, Long subjectId) {
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new IllegalArgumentException("Subject not found: " + subjectId));
        if (a.admin()) return subject;
        if (a.deptAdmin() && departmentScopeService.isUserAuthorizedForDepartmentName(a.username(), subject.getDepartment())) {
            return subject;
        }
        boolean allowed = manageableSubjects(a).stream().anyMatch(s -> s.getId().equals(subjectId));
        if (!allowed) throw new AccessDeniedException("You do not manage questions for this subject.");
        return subject;
    }

    // ------------------------------------------------------------------------ reads

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listSubjects(UserDetails userDetails) {
        List<Subject> subjects = manageableSubjects(actor(userDetails));
        Map<Long, Long> counts = new HashMap<>();
        if (!subjects.isEmpty()) {
            for (Object[] r : questionRepository.countActiveBySubject(subjects.stream().map(Subject::getId).toList())) {
                counts.put((Long) r[0], ((Number) r[1]).longValue());
            }
        }
        return subjects.stream().map(s -> {
            Map<String, Object> m = subjectInfo(s);
            m.put("activeQuestions", counts.getOrDefault(s.getId(), 0L));
            return m;
        }).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getBank(UserDetails userDetails, Long subjectId) {
        Actor a = actor(userDetails);
        Subject subject = requireSubject(a, subjectId);
        List<DiagnosticQuestion> questions = questionRepository.findBankBySubjectId(subjectId);
        List<SyllabusTopic> topics = activeTopics(subjectId);

        Map<Long, Long> activeByTopic = questions.stream()
                .filter(QuestionBankService::isActive)
                .collect(Collectors.groupingBy(q -> q.getTopic().getId(), Collectors.counting()));

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("subject", subjectInfo(subject));
        res.put("topics", topics.stream().map(t -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("unitNumber", t.getUnitNumber());
            m.put("title", t.getTopicName());
            m.put("activeQuestions", activeByTopic.getOrDefault(t.getId(), 0L));
            return m;
        }).toList());
        res.put("questions", questions.stream().map(QuestionBankService::toDto).toList());
        res.put("activeQuestions", questions.stream().filter(QuestionBankService::isActive).count());
        res.put("archivedQuestions", questions.stream().filter(q -> !isActive(q)).count());
        res.put("diagnosticQuiz", quizRepository.findBySubjectId(subjectId).stream()
                .min(Comparator.comparing(DiagnosticQuiz::getId))
                .map(qz -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", qz.getId());
                    m.put("title", qz.getTitle());
                    m.put("active", !Boolean.FALSE.equals(qz.getIsActive()));
                    m.put("activeQuestions", questionRepository.countActiveByQuizId(qz.getId()));
                    return m;
                }).orElse(null));
        return res;
    }

    // ----------------------------------------------------------------------- writes

    @Transactional
    public Map<String, Object> create(UserDetails userDetails, Long subjectId, QuestionBankRequest raw) {
        Actor a = actor(userDetails);
        Subject subject = requireSubject(a, subjectId);
        QuestionBankRequest req = QuestionBankRules.normalize(raw);
        throwIfInvalid(QuestionBankRules.validate(req));
        SyllabusTopic topic = requireTopicOfSubject(req.getTopicId(), subject);
        requireNotDuplicate(subjectId, req.getQuestionText(), null);

        DiagnosticQuiz quiz = ensureQuiz(subject);
        DiagnosticQuestion q = new DiagnosticQuestion();
        q.setQuiz(quiz);
        q.setCreatedBy(a.username());
        apply(q, req, topic, a.username());
        q.setIsActive(true);
        q = questionRepository.save(q);
        syncQuiz(quiz);

        audit("QUESTION_CREATED", q, subject, topic, a.username(), "Info");
        return toDto(q);
    }

    @Transactional
    public Map<String, Object> update(UserDetails userDetails, Long questionId, QuestionBankRequest raw) {
        Actor a = actor(userDetails);
        DiagnosticQuestion q = loadQuestion(questionId);
        Subject subject = requireSubject(a, q.getQuiz().getSubject().getId());
        QuestionBankRequest req = QuestionBankRules.normalize(raw);
        throwIfInvalid(QuestionBankRules.validate(req));
        SyllabusTopic topic = requireTopicOfSubject(req.getTopicId(), subject);
        requireNotDuplicate(subject.getId(), req.getQuestionText(), q.getId());

        apply(q, req, topic, a.username());
        q = questionRepository.save(q);
        audit("QUESTION_UPDATED", q, subject, topic, a.username(), "Info");
        return toDto(q);
    }

    @Transactional
    public Map<String, Object> setActive(UserDetails userDetails, Long questionId, boolean active) {
        Actor a = actor(userDetails);
        DiagnosticQuestion q = loadQuestion(questionId);
        Subject subject = requireSubject(a, q.getQuiz().getSubject().getId());
        if (active) {
            requireNotDuplicate(subject.getId(), q.getQuestionText(), q.getId());
        }
        q.setIsActive(active);
        q.setUpdatedBy(a.username());
        q = questionRepository.save(q);
        syncQuiz(q.getQuiz());
        audit(active ? "QUESTION_RESTORED" : "QUESTION_ARCHIVED", q, subject, q.getTopic(), a.username(),
                active ? "Info" : "Warning");
        return toDto(q);
    }

    /**
     * Validates a CSV (template columns) and, unless {@code dryRun}, imports it. The import is
     * all-or-nothing: if any row has a problem nothing is saved and every problem is reported.
     */
    @Transactional
    public Map<String, Object> importCsv(UserDetails userDetails, Long subjectId, String csv, boolean dryRun) {
        Actor a = actor(userDetails);
        Subject subject = requireSubject(a, subjectId);
        if (csv == null || csv.isBlank()) throw new IllegalArgumentException("The CSV file is empty.");
        if (csv.length() > QuestionBankRules.MAX_IMPORT_CHARS) {
            throw new IllegalArgumentException("The CSV file is too large (max 1 MB).");
        }

        List<QuestionBankRules.CsvRow> rows = new ArrayList<>(QuestionBankRules.parseCsv(csv));
        if (!rows.isEmpty() && QuestionBankRules.isHeader(rows.get(0))) rows.remove(0);
        if (rows.isEmpty()) throw new IllegalArgumentException("The CSV file has no question rows.");
        if (rows.size() > QuestionBankRules.MAX_IMPORT_ROWS) {
            throw new IllegalArgumentException("At most " + QuestionBankRules.MAX_IMPORT_ROWS + " questions can be imported at once.");
        }

        List<SyllabusTopic> topics = activeTopics(subjectId);
        Set<String> existing = questionRepository.findByQuizSubjectId(subjectId).stream()
                .map(q -> QuestionBankRules.canonical(q.getQuestionText()))
                .collect(Collectors.toCollection(HashSet::new));
        Set<String> inFile = new HashSet<>();

        List<Map<String, Object>> report = new ArrayList<>();
        List<Object[]> valid = new ArrayList<>();
        int errorRows = 0;
        for (QuestionBankRules.CsvRow row : rows) {
            List<String> errors = new ArrayList<>();
            String topicCell = QuestionBankRules.cell(row.cells(), 0);
            SyllabusTopic topic = resolveTopic(topics, topicCell);
            if (topic == null) {
                errors.add(topicCell == null || topicCell.isBlank()
                        ? "Topic is required (unit number or exact topic title)."
                        : "Topic '" + topicCell.trim() + "' is not a topic of this subject.");
            }
            QuestionBankRequest req = QuestionBankRules.toRequest(row, topic != null ? topic.getId() : -1L);
            errors.addAll(QuestionBankRules.validate(req));
            String key = QuestionBankRules.canonical(req.getQuestionText());
            if (!key.isEmpty()) {
                if (existing.contains(key)) errors.add("This question already exists in the bank.");
                else if (!inFile.add(key)) errors.add("This question appears more than once in the file.");
            }

            Map<String, Object> r = new LinkedHashMap<>();
            r.put("line", row.line());
            r.put("topic", topic != null ? topic.getTopicName() : topicCell);
            r.put("question", req.getQuestionText());
            r.put("correctOption", req.getCorrectOption());
            r.put("errors", errors);
            report.add(r);
            if (errors.isEmpty()) valid.add(new Object[]{req, topic});
            else errorRows++;
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("rows", report);
        res.put("validRows", valid.size());
        res.put("errorRows", errorRows);
        res.put("imported", 0);
        if (dryRun || errorRows > 0) {
            res.put("dryRun", dryRun);
            return res;
        }

        DiagnosticQuiz quiz = ensureQuiz(subject);
        for (Object[] v : valid) {
            DiagnosticQuestion q = new DiagnosticQuestion();
            q.setQuiz(quiz);
            q.setCreatedBy(a.username());
            apply(q, (QuestionBankRequest) v[0], (SyllabusTopic) v[1], a.username());
            q.setIsActive(true);
            questionRepository.save(q);
        }
        syncQuiz(quiz);
        auditLogService.record("QUESTIONS_IMPORTED", "Subject " + subject.getCode(), subject.getDepartment(),
                valid.size() + " question(s) imported from CSV into " + subject.getCode() + " " + subject.getSubjectName(),
                "Info", a.username());
        res.put("dryRun", false);
        res.put("imported", valid.size());
        return res;
    }

    // ---------------------------------------------------------------------- helpers

    private static boolean isActive(DiagnosticQuestion q) {
        return !Boolean.FALSE.equals(q.getIsActive());
    }

    private List<SyllabusTopic> activeTopics(Long subjectId) {
        return topicRepository.findBySubjectId(subjectId).stream()
                .filter(t -> !Boolean.FALSE.equals(t.getIsActive()))
                .sorted(Comparator.comparing((SyllabusTopic t) -> t.getUnitNumber() == null ? Integer.MAX_VALUE : t.getUnitNumber())
                        .thenComparing(SyllabusTopic::getId))
                .toList();
    }

    /** CSV topic cell: unit number ("3", "Unit 3") or the exact topic title (case-insensitive). */
    public static SyllabusTopic resolveTopic(List<SyllabusTopic> topics, String cell) {
        if (cell == null || cell.isBlank()) return null;
        String c = cell.trim();
        String digits = c.toLowerCase(Locale.ROOT).replaceFirst("^unit\\s*", "");
        if (digits.matches("\\d{1,2}")) {
            int unit = Integer.parseInt(digits);
            return topics.stream().filter(t -> t.getUnitNumber() != null && t.getUnitNumber() == unit).findFirst().orElse(null);
        }
        String key = QuestionBankRules.canonical(c);
        return topics.stream().filter(t -> QuestionBankRules.canonical(t.getTopicName()).equals(key)).findFirst().orElse(null);
    }

    private SyllabusTopic requireTopicOfSubject(Long topicId, Subject subject) {
        SyllabusTopic topic = topicRepository.findById(topicId)
                .orElseThrow(() -> new IllegalArgumentException("Topic not found: " + topicId));
        if (topic.getSubject() == null || !topic.getSubject().getId().equals(subject.getId())) {
            throw new IllegalArgumentException("That topic does not belong to " + subject.getSubjectName() + ".");
        }
        return topic;
    }

    private void requireNotDuplicate(Long subjectId, String questionText, Long ignoreId) {
        String key = QuestionBankRules.canonical(questionText);
        boolean dup = questionRepository.findByQuizSubjectId(subjectId).stream()
                .anyMatch(q -> !q.getId().equals(ignoreId) && QuestionBankRules.canonical(q.getQuestionText()).equals(key));
        if (dup) throw new IllegalArgumentException("A question with the same text already exists in this subject.");
    }

    private DiagnosticQuestion loadQuestion(Long id) {
        return questionRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new IllegalArgumentException("Question not found: " + id));
    }

    private static void throwIfInvalid(List<String> errors) {
        if (!errors.isEmpty()) throw new IllegalArgumentException(String.join(" ", errors));
    }

    private static void apply(DiagnosticQuestion q, QuestionBankRequest r, SyllabusTopic topic, String username) {
        q.setTopic(topic);
        q.setQuestionText(r.getQuestionText());
        q.setOptionA(r.getOptionA());
        q.setOptionB(r.getOptionB());
        q.setOptionC(r.getOptionC());
        q.setOptionD(r.getOptionD());
        q.setCorrectOption(r.getCorrectOption());
        q.setExplanation(r.getExplanation());
        q.setDifficultyLevel(r.getDifficulty());
        q.setUpdatedBy(username);
    }

    /** The subject's diagnostic quiz (oldest one), created on first use. */
    private DiagnosticQuiz ensureQuiz(Subject subject) {
        return quizRepository.findBySubjectId(subject.getId()).stream()
                .min(Comparator.comparing(DiagnosticQuiz::getId))
                .orElseGet(() -> {
                    DiagnosticQuiz quiz = new DiagnosticQuiz();
                    quiz.setTitle("Diagnostic Test: " + subject.getSubjectName());
                    quiz.setSubject(subject);
                    quiz.setTargetYearCode(QuestionBankRules.yearCodeForSemester(
                            subject.getSemester() != null ? subject.getSemester().getSemesterNumber() : null));
                    quiz.setDescription("Topic-level diagnostic for " + subject.getSubjectName()
                            + ", built from the faculty question bank.");
                    quiz.setDurationMinutes(30);
                    quiz.setTotalQuestions(0);
                    quiz.setIsActive(false);
                    return quizRepository.save(quiz);
                });
    }

    /** Keeps the quiz's question count current; a quiz with no active questions is hidden from students. */
    private void syncQuiz(DiagnosticQuiz quiz) {
        long active = questionRepository.countActiveByQuizId(quiz.getId());
        quiz.setTotalQuestions((int) active);
        quiz.setIsActive(active > 0);
        quizRepository.save(quiz);
    }

    private void audit(String action, DiagnosticQuestion q, Subject subject, SyllabusTopic topic, String username, String severity) {
        String text = q.getQuestionText();
        String preview = text.length() > 80 ? text.substring(0, 80) + "..." : text;
        auditLogService.record(action, "Question #" + q.getId(), subject.getDepartment(),
                subject.getCode() + " / " + (topic != null ? topic.getTopicName() : "-") + ": " + preview,
                severity, username);
    }

    private static Map<String, Object> subjectInfo(Subject s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("code", s.getCode());
        m.put("name", s.getSubjectName());
        m.put("department", s.getDepartment());
        m.put("semesterNumber", s.getSemester() != null ? s.getSemester().getSemesterNumber() : null);
        return m;
    }

    private static Map<String, Object> toDto(DiagnosticQuestion q) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", q.getId());
        m.put("topicId", q.getTopic() != null ? q.getTopic().getId() : null);
        m.put("topicTitle", q.getTopic() != null ? q.getTopic().getTopicName() : null);
        m.put("unitNumber", q.getTopic() != null ? q.getTopic().getUnitNumber() : null);
        m.put("questionText", q.getQuestionText());
        m.put("optionA", q.getOptionA());
        m.put("optionB", q.getOptionB());
        m.put("optionC", q.getOptionC());
        m.put("optionD", q.getOptionD());
        m.put("correctOption", q.getCorrectOption());
        m.put("explanation", q.getExplanation());
        m.put("difficulty", q.getDifficultyLevel());
        m.put("active", isActive(q));
        m.put("createdBy", q.getCreatedBy());
        m.put("updatedBy", q.getUpdatedBy());
        m.put("createdAt", q.getCreatedAt());
        m.put("updatedAt", q.getUpdatedAt());
        return m;
    }
}
