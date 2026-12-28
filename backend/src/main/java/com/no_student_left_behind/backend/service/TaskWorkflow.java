package com.no_student_left_behind.backend.service;

import com.no_student_left_behind.backend.dto.TaskWork.*;
import com.no_student_left_behind.backend.entity.*;
import com.no_student_left_behind.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URI;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class TaskWorkflow {
    private final TeachingScopeService teaching;
    private final StaffScopeService staff;
    private final FacultyAssignmentRepository assignments;
    private final AssessmentSchemeRepository schemes;
    private final ExamAssessmentScoreRepository scores;
    private final SubjectEnrollmentRepository enrollments;
    private final com.no_student_left_behind.backend.config.InstitutionalPolicyProperties policy;
    private final AssignedMicroTaskRepository tasks;
    private final TaskActivityRepository events;
    private final TaskAttachmentRepository attachments;
    private final StudentProfileRepository students;
    private final SyllabusTopicRepository topics;
    private final AdvisoryPointsLedgerRepository ledger;
    private static final Set<String> OPEN = Set.of("PENDING", "IN_PROGRESS", "NEEDS_REVISION");
    private static final String SUBMITTED = "SUBMITTED_FOR_REVIEW";

    public Long assign(Create input, UserDetails caller) {
        var scope = teaching.requireAllocated(caller, input.subjectId());
        var student = teaching.requireStudent(scope, input.studentId());
        var topic = input.topicId() == null ? null : topics.findById(input.topicId())
                .filter(t -> t.getSubject().getId().equals(input.subjectId()))
                .orElseThrow(() -> new IllegalArgumentException("Choose a topic in this subject."));
        boolean quiz = "QUIZ".equals(input.mode());
        if (quiz && blank(input.answer())) throw new IllegalArgumentException("Enter the quiz answer.");
        var task = tasks.save(AssignedMicroTask.builder().studentProfile(student).subject(scope.subject())
                .topic(topic).title(input.title().trim()).description(input.instructions().trim())
                .category("ASSIGNMENT").taskType(input.type().trim()).submissionMode(input.mode())
                .priority(input.priority()).dueDate(input.dueDate()).dueTimeStr(input.dueDate().toString())
                .pointsReward(input.points()).assignedBy(scope.actor().faculty())
                .quizAnswer(quiz ? input.answer().trim() : null).build());
        log(task, caller.getUsername(), "ASSIGNED", null, null, null);
        return task.getId();
    }

    @Transactional(readOnly = true)
    public List<Unpublished> unpublished(Long subjectId, UserDetails caller) {
        var scope = teaching.requireAllocated(caller, subjectId);
        return assignments.unpublishedGeneral(subjectId, scope.actor().faculty().getId()).stream()
                .map(a -> new Unpublished(a.getId(), a.getTitle(), a.getDescription(),
                        AssignmentQuestions.parse(a.getQuestionsJson()), a.getDueDate(), a.getPointsReward()))
                .toList();
    }

    /** Take one snapshot of the uploader's current roster. Never distribute old work on a student read. */
    public int publishGeneral(Long id, Publish input, UserDetails caller) {
        var assignment = assignments.lockForPublication(id)
                .orElseThrow(() -> new IllegalArgumentException("Assignment not found."));
        var scope = teaching.requireAllocated(caller, assignment.getSubject().getId());
        var teacher = scope.actor().faculty();
        if (assignment.getFacultyProfile() == null || !teacher.getId().equals(assignment.getFacultyProfile().getId()))
            throw new AccessDeniedException("Only the uploader can publish this assignment.");
        if (!"GENERAL".equals(assignment.getAssignmentType()) || !Boolean.TRUE.equals(assignment.getIsActive()))
            throw new IllegalArgumentException("Choose an active general assignment.");
        if (tasks.existsByFacultyAssignmentId(id))
            throw new IllegalStateException("This assignment has already been published.");
        if (input.dueDate() == null || input.dueDate().isBefore(LocalDate.now()))
            throw new IllegalArgumentException("Choose a deadline today or later.");
        if (input.mode() == null || !Set.of("FILE", "LINK", "PHYSICAL").contains(input.mode()))
            throw new IllegalArgumentException("Choose a file, link or physical hand-in.");
        if (blank(assignment.getDescription()) && AssignmentQuestions.parse(assignment.getQuestionsJson()).isEmpty())
            throw new IllegalArgumentException("Add instructions or questions before publishing.");
        var roster = teaching.roster(scope);
        if (roster.isEmpty()) throw new IllegalStateException("No active students in your allocated class. Check the roster first.");
        assignment.setDueDate(input.dueDate());
        assignment.setDueTimeStr(input.dueDate().toString());
        for (var student : roster) {
            var task = tasks.save(AssignedMicroTask.builder()
                    .facultyAssignment(assignment).assignedBy(teacher).studentProfile(student).subject(scope.subject())
                    .title(assignment.getTitle()).description(assignment.getDescription()).category("GENERAL_ASSIGNMENT")
                    .taskType("General assignment").submissionMode(input.mode()).pointsReward(assignment.getPointsReward())
                    .drillKey("GENERAL-" + id + "-" + student.getId())
                    .dueDate(input.dueDate()).dueTimeStr(input.dueDate().toString()).build());
            log(task, caller.getUsername(), "ASSIGNED", null, null, null);
        }
        return roster.size();
    }

    @Transactional(readOnly = true)
    public List<Item> board(Long subjectId, UserDetails caller) {
        var roster = teaching.rosterIds(teaching.requireAllocated(caller, subjectId));
        return items(tasks.findBySubjectId(subjectId).stream()
                .filter(t -> roster.contains(t.getStudentProfile().getId())).toList());
    }

    @Transactional(readOnly = true)
    public List<Item> mine(String username) {
        var student = students.findByUserUsername(username).orElseThrow(() -> new AccessDeniedException("Student account required."));
        return items(tasks.findByStudentProfileIdOrderByDueDateAsc(student.getId()));
    }

    private List<Item> items(List<AssignedMicroTask> source) {
        var work = source.stream().filter(AssignedMicroTask::requiresReviewWorkflow)
                .sorted(Comparator.comparing(AssignedMicroTask::getDueDate, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        if (work.isEmpty()) return List.of();
        var history = events.findByTaskIdInOrderByIdDesc(work.stream().map(AssignedMicroTask::getId).toList())
                .stream().collect(Collectors.groupingBy(e -> e.getTask().getId(), Collectors.mapping(e ->
                        new Event(e.getId(), e.getActor(), e.getAction(), e.getNotes(), e.getEvidenceUrl(),
                                e.getFilename(), e.getOccurredAt()), Collectors.toList())));
        Map<Long, List<String>> questions = new HashMap<>();
        return work.stream().map(t -> {
            var p = t.getStudentProfile();
            var trail = history.getOrDefault(t.getId(), List.of());
            if (t.getSubmittedAt() != null && trail.stream().noneMatch(event -> "SUBMITTED".equals(event.action()))) {
                trail = new ArrayList<>(trail);
                trail.add(new Event(null, p.getUser().getUsername(), "SUBMITTED", t.getStudentSubmissionNotes(), null, null, t.getSubmittedAt()));
            }
            var teacher = t.getAssignedBy();
            if (teacher == null && t.getFacultyAssignment() != null) teacher = t.getFacultyAssignment().getFacultyProfile();
            var assignment = t.getFacultyAssignment();
            var status = SUBMITTED.equals(t.getStatus()) && !trail.isEmpty() && "REVIEW_STARTED".equals(trail.getFirst().action())
                    ? "UNDER_REVIEW" : t.getStatus();
            return new Item(t.getId(), p.getId(), name(p.getUser()), p.getRollNumber(),
                    t.getSubject() == null ? null : t.getSubject().getName(), t.getTopic() == null ? null : t.getTopic().getTitle(),
                    t.getTitle(), t.getDescription(), t.getTaskType() == null ? t.getCategory() : t.getTaskType(),
                    mode(t), t.getPriority(), t.getDueDate(), t.getPointsReward(), teacher == null ? null : name(teacher.getUser()),
                    status, overdue(t), t.getCreatedAt(), t.getSubmittedAt(), t.getCompletedAt(), t.getVerifiedByFacultyName(),
                    t.getVerificationRemarks(), trail, assignment == null ? null : assignment.getId(), t.getCategory(),
                    assignment == null ? List.of() : questions.computeIfAbsent(assignment.getId(),
                            ignored -> AssignmentQuestions.parse(assignment.getQuestionsJson())));
        }).toList();
    }

    private static String name(User user) {
        return (user.getFirstName() + " " + user.getLastName()).trim();
    }

    private static String mode(AssignedMicroTask task) {
        return task.getSubmissionMode() == null ? "PHYSICAL" : task.getSubmissionMode();
    }

    private static boolean overdue(AssignedMicroTask task) {
        return OPEN.contains(task.getStatus()) && task.getDueDate() != null && task.getDueDate().isBefore(LocalDate.now());
    }

    private AssignedMicroTask lock(Long id) {
        return tasks.lockForReview(id).filter(AssignedMicroTask::requiresReviewWorkflow)
                .orElseThrow(() -> new IllegalArgumentException("Assignment not found."));
    }

    private void owner(AssignedMicroTask task, String username) {
        if (!task.getStudentProfile().getUser().getUsername().equals(username))
            throw new AccessDeniedException("This assignment belongs to another student.");
    }

    private TeachingScopeService.Scope reviewer(AssignedMicroTask task, UserDetails caller) {
        if (task.getSubject() == null) throw new IllegalArgumentException("A subject is required.");
        var scope = teaching.requireAllocated(caller, task.getSubject().getId());
        teaching.requireStudent(scope, task.getStudentProfile().getId());
        return scope;
    }

    public void start(Long id, String username) {
        var task = lock(id);
        owner(task, username);
        if (!"PENDING".equals(task.getStatus())) throw new IllegalStateException("Task already started.");
        task.setStatus("IN_PROGRESS");
        log(task, username, "STARTED", null, null, null);
    }

    public void submit(Long id, String username, String notes, String url, MultipartFile file) {
        var task = lock(id);
        owner(task, username);
        if (!OPEN.contains(task.getStatus()) || Boolean.TRUE.equals(task.getIsPhysicallyVerified()))
            throw new IllegalStateException("This task is already submitted or completed.");
        if (notes != null && notes.length() > 2000) throw new IllegalArgumentException("Use at most 2000 characters.");
        String mode = mode(task);
        byte[] bytes = null;
        String filename = null;
        if ("FILE".equals(mode) || "CERTIFICATE".equals(mode)) {
            if (file == null || file.isEmpty() || file.getSize() > 5 * 1024 * 1024)
                throw new IllegalArgumentException("Choose a PDF, JPEG or PNG up to 5 MB.");
            try {
                bytes = file.getBytes();
            } catch (IOException ex) {
                throw new IllegalArgumentException("Could not read the attachment.");
            }
            filename = "evidence-" + id + extension(bytes);
        } else if ("LINK".equals(mode)) {
            if (blank(url) || url.length() > 2048) throw new IllegalArgumentException("Enter a valid HTTPS link.");
            var uri = URI.create(url);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null)
                throw new IllegalArgumentException("Use an HTTPS link without embedded credentials.");
        } else if (blank(notes)) {
            throw new IllegalArgumentException("Enter your answer or describe the hand-in.");
        }
        task.setStatus(SUBMITTED);
        task.setSubmittedAt(LocalDateTime.now());
        task.setStudentSubmissionNotes(notes);
        var entry = log(task, username, "SUBMITTED", notes, "LINK".equals(mode) ? url : null, filename);
        if (bytes != null) attachments.save(new TaskAttachment(null, entry, bytes));
        if ("QUIZ".equals(mode)) {
            if (notes.trim().equalsIgnoreCase(task.getQuizAnswer())) {
                complete(task, "Automatic quiz check", "Correct answer.");
            } else {
                sendBack(task, "Automatic quiz check", "Incorrect answer. Review the question and try again.");
            }
        }
    }

    private static String extension(byte[] bytes) {
        if (bytes.length >= 5 && new String(bytes, 0, 5, java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-")) return ".pdf";
        if (bytes.length >= 3 && bytes[0] == (byte) 255 && bytes[1] == (byte) 216 && bytes[2] == (byte) 255) return ".jpg";
        if (bytes.length >= 8 && Arrays.equals(Arrays.copyOf(bytes, 8), new byte[]{(byte)137,80,78,71,13,10,26,10})) return ".png";
        throw new IllegalArgumentException("Only PDF, JPEG and PNG files are accepted.");
    }

    @Transactional(readOnly = true)
    public TaskAttachment download(Long activityId, UserDetails caller) {
        var event = events.findById(activityId).orElseThrow(() -> new IllegalArgumentException("Evidence not found."));
        var task = event.getTask();
        if (!task.getStudentProfile().getUser().getUsername().equals(caller.getUsername())) reviewer(task, caller);
        return attachments.findById(activityId).orElseThrow(() -> new IllegalArgumentException("Attachment not found."));
    }

    public void decide(Long id, Decision decision, UserDetails caller) {
        var task = lock(id);
        var scope = reviewer(task, caller);
        String actor = caller.getUsername();
        String feedback = decision.feedback();
        switch (decision.action()) {
            case "REMIND", "ESCALATE" -> {
                if (!OPEN.contains(task.getStatus())) throw new IllegalStateException("This task is no longer outstanding.");
                if ("ESCALATE".equals(decision.action()) && !overdue(task)) throw new IllegalStateException("Only overdue work can be escalated.");
                if ("ESCALATE".equals(decision.action()) && blank(feedback))
                    throw new IllegalArgumentException("Describe why department follow-up is needed.");
                log(task, actor, decision.action(), blank(feedback) ? "Please submit your work." : feedback, null, null);
            }
            case "BEGIN_REVIEW", "APPROVE", "RETURN" -> {
                var history = events.findByTaskIdInOrderByIdDesc(List.of(id));
                var latest = history.stream()
                        .filter(e -> "SUBMITTED".equals(e.getAction())).findFirst().map(TaskActivity::getId).orElse(null);
                if (!Objects.equals(latest, decision.submissionId())) throw new IllegalStateException("Submission changed. Refresh and review the latest attempt.");
                requireSubmitted(task);
                if ("BEGIN_REVIEW".equals(decision.action())) {
                    if (history.isEmpty() || !"REVIEW_STARTED".equals(history.getFirst().getAction()))
                        log(task, actor, "REVIEW_STARTED", null, null, null);
                    return;
                }
                if (blank(feedback)) throw new IllegalArgumentException("Enter your review comments.");
                if ("RETURN".equals(decision.action())) sendBack(task, actor, feedback);
                else complete(task, name(scope.actor().faculty().getUser()), feedback);
            }
            default -> throw new IllegalArgumentException("Unknown review action.");
        }
    }

    public Map<String, Object> verifyPhysical(Long id, String remarks, UserDetails caller) {
        var task = lock(id);
        var scope = reviewer(task, caller);
        if (!"PHYSICAL".equals(mode(task))) throw new IllegalArgumentException("Review the submitted evidence in Task Review.");
        requireSubmitted(task);
        if (blank(remarks) || remarks.length() > 255) throw new IllegalArgumentException("Enter verification remarks up to 255 characters.");
        String teacher = name(scope.actor().faculty().getUser());
        complete(task, teacher, remarks);
        return Map.of("success", true, "taskId", id, "status", "COMPLETED_VERIFIED", "verifiedBy", teacher,
                "pointsAwarded", task.getPointsReward(), "message", "Physical assignment verified.");
    }

    private void requireSubmitted(AssignedMicroTask task) {
        if (!SUBMITTED.equals(task.getStatus()) || task.getSubmittedAt() == null || task.getCompletedAt() != null
                || Boolean.TRUE.equals(task.getIsPhysicallyVerified()))
            throw new IllegalStateException("A pending student submission is required before review.");
    }

    private void sendBack(AssignedMicroTask task, String actor, String feedback) {
        task.setStatus("NEEDS_REVISION");
        task.setVerificationRemarks(feedback);
        log(task, actor, "RETURNED", feedback, null, null);
    }

    private void complete(AssignedMicroTask task, String teacher, String feedback) {
        requireSubmitted(task);
        task.setStatus("COMPLETED");
        task.setCompletedAt(LocalDateTime.now());
        task.setIsPhysicallyVerified(Set.of("PHYSICAL", "DEMO").contains(mode(task)));
        task.setVerifiedByFacultyName(teacher);
        task.setVerificationRemarks(feedback);
        int points = task.getPointsReward();
        var student = task.getStudentProfile();
        if (points > 0) {
            students.creditPoints(student.getId(), points);
            ledger.save(AdvisoryPointsLedger.builder().studentProfile(student).pointsDelta(points)
                    .runningBalance(students.currentPoints(student.getId()))
                    .activityType(Boolean.TRUE.equals(task.getIsPhysicallyVerified()) ? "PHYSICAL_ASSIGNMENT_VERIFICATION" : "TASK_APPROVAL")
                    .referenceId("TASK-" + task.getId()).description("Task " + task.getId() + " verified by " + teacher)
                    .recordedAt(task.getCompletedAt()).build());
        }
        log(task, teacher, "VERIFIED", feedback, null, null);
    }

    private TaskActivity log(AssignedMicroTask task, String actor, String action, String notes, String url, String filename) {
        return events.save(TaskActivity.builder().task(task).actor(actor).action(action)
                .notes(notes).evidenceUrl(url).filename(filename).build());
    }

    private static boolean blank(String text) { return text == null || text.isBlank(); }

    /** Older marks may predate persistent remedial tasks. Materialize only on an authorized write. */
    public void handInExam(Long subjectId, String code, String notes, String username) {
        var student = students.findByUserUsername(username).orElseThrow(() -> new AccessDeniedException("Student required."));
        var scheme = schemes.requirePublished(subjectId);
        var component = scheme.requireActiveComponent(code);
        if (enrollments.findByStudentProfileIdAndSubjectId(student.getId(), subjectId).isEmpty())
            throw new AccessDeniedException("You are not enrolled in this subject.");
        var score = scores.findByStudentProfileIdAndSubjectIdAndExamType(student.getId(), subjectId, component.getComponentCode())
                .stream().findFirst().orElseThrow(() -> new IllegalArgumentException("No mark found."));
        if (Boolean.TRUE.equals(score.getIsExempt()) || "PENDING".equals(score.getStatus()) || "EXEMPT".equals(score.getStatus())
                || score.getPercentage() == null || score.getPercentage() >= scheme.getRemediationThresholdPercentage().doubleValue())
            throw new IllegalArgumentException("No remedial assignment required.");
        var task = ensureExamTask(score, score.getEvaluator());
        submit(task.getId(), username, notes, null, null);
    }

    public AssignedMicroTask ensureExamTask(ExamAssessmentScore score, FacultyProfile teacher) {
        var student = score.getStudentProfile();
        var subject = score.getSubject();
        var code = score.getExamType();
        var linked = assignments.findFirstBySubjectIdAndExamTypeAndAssignmentType(subject.getId(), code, "TEST_LINKED");
        var key = "CIE-" + score.getId();
        var priorDrill = tasks.findByStudentProfileIdAndDrillKey(student.getId(), key);
        // Keep already-completed legacy self-study drills intact.
        boolean legacyCompleted = priorDrill.filter(t -> t.getExamType() == null && !"PENDING".equals(t.getStatus())).isPresent();
        var task = tasks.findFirstByStudentProfileIdAndSubjectIdAndExamType(student.getId(), subject.getId(), code)
                .or(() -> priorDrill.filter(t -> !legacyCompleted))
                .orElseGet(() -> AssignedMicroTask.builder().studentProfile(student).subject(subject)
                        .drillKey(legacyCompleted ? "REVIEW-" + score.getId() : key).priority("HIGH")
                        .dueDate(linked.map(FacultyAssignment::getDueDate).orElse(LocalDate.now().plusDays(policy.getDefaultRemedialDueDays())))
                        .pointsReward(linked.map(FacultyAssignment::getPointsReward).orElse(policy.getRemedialPhysicalVerificationPoints()))
                        .build());
        if (!"PENDING".equals(task.getStatus())) return task;
        task.setTopic(score.getTopic());
        task.setExamType(code);
        task.setExamScorePercentage(score.getPercentage());
        task.setAssignedBy(linked.map(FacultyAssignment::getFacultyProfile).orElse(teacher));
        task.setCategory("EXAM_REMEDIAL");
        task.setSubmissionMode("PHYSICAL");
        task.setFacultyAssignment(linked.orElse(null));
        task.setTitle(linked.map(FacultyAssignment::getTitle).orElse("Remedial work · " + subject.getName() + " · " + code));
        task.setDescription(linked.map(FacultyAssignment::getDescription)
                .orElse("Review the questions in Exam Results & Remedial and show your work to your teacher."));
        return tasks.save(task);
    }


    @Transactional(readOnly = true)
    public List<Escalation> escalations(UserDetails caller) {
        var actor = staff.actor(caller, "Administrator access required.");
        if (!actor.staffAdmin()) throw new AccessDeniedException("Administrator access required.");
        var departments = actor.admin() ? List.<String>of() : staff.manageableDepartments(actor);
        return events.activeEscalations(LocalDate.now()).stream()
                .filter(e -> actor.admin() || departments.stream().anyMatch(d ->
                        d.equalsIgnoreCase(e.getTask().getSubject().getDepartment())))
                .map(e -> {
                    var t = e.getTask();
                    var p = t.getStudentProfile();
                    return new Escalation(t.getId(), t.getTitle(), name(p.getUser()), p.getRollNumber(),
                            t.getSubject().getDepartment(), t.getSubject().getName(), e.getActor(),
                            e.getNotes(), t.getDueDate(), e.getOccurredAt());
                }).toList();
    }

}
