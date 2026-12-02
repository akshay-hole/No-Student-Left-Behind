DOCUMENT TRANSFER TO ANTIGRAVITY
Filename: No_Student_Left_Behind_Source_of_Truth.md
Purpose: Original project requirements and product concept extracted from AI_Academic_Progress_Tracker.pdf. Preserve the source's terminology, organization, framing and level of detail. Do not silently replace requirements. Any later implementation decisions must be tracked separately and reconciled explicitly.

--- BEGIN DOCUMENT ---

# No Student Left Behind

## A Four-Year AI-Assisted Academic Progress Tracking & Career Guidance System

> Source: `AI_Academic_Progress_Tracker.pdf`
> Purpose: Markdown reference for implementation agents. This document preserves the project concept, workflow, architecture, role definitions, research framing, comparison, limitations, and future enhancements represented in the source PDF. Where a page is primarily diagrammatic, its meaning is described in text.

------------------------------------------------------------------------

## 1. Project Overview

**Project title:** No Student Left Behind  
**Subtitle:** A Four-Year AI-Assisted Academic Progress Tracking & Career Guidance System

The project aims to bridge the gap from first-year fundamentals to final-year employability through a continuous academic memory.

### The central problem: academic amnesia

An engineering degree spans four years, but institutional memory often lasts only one semester. Weak topics may be known to one teacher for one semester, then that knowledge is effectively discarded when the semester ends. Systemic gaps remain hidden, and students may receive generic advice repeatedly.

**Illustrative example from the project:** A student struggles with pointers in Second Year (SE) and memory management in Third Year (TE). These can be related symptoms of a low-level programming concepts gap. If records are not connected across years, the persistent gap may go unnoticed.

## 2. Existing Tools and the Gap

The PDF describes existing tools as solving isolated parts of the student journey, without remembering the student across all four years.

| Existing tool | What it does | What is missing |
|---|---|---|
| University LMS (Moodle) | Stores grades and attendance | Does not identify which topic is weak |
| Practice platforms (LeetCode) | Offers practice problems | Not linked to the student's real syllabus gaps |
| Course hubs (Coursera) | Provides online courses | Recommends generally, not by diagnosed gaps |
| Career surveys | Asks about student interests | Ignores years of actual academic performance |

**Project gap:** Longitudinal academic memory—a continuous record that connects a student's learning history across the degree.

## 3. The Continuous Six-Step Loop

The project repeats one learning-improvement loop every semester, from FE through SE and TE to BE.

### Step 1 — Diagnose

Subject-wise quizzes identify exact weak topics, rather than relying only on a low overall mark.

### Step 2 — Assign

AI suggests daily micro-tasks and targeted bootcamps or learning opportunities matched to weak topics and the current syllabus. Example task formats include a coding problem, short reading, or focused drill.

### Step 3 — Track

The system securely records whether the student completes the assigned work.

### Step 4 — Re-assess

Weak topics are tested again to determine whether the student has improved.

### Step 5 — Points update

Task completion and reassessment results contribute to performance points.

### Step 6 — Recommend

By Final Year (BE), trends accumulated over the four years are used to suggest a career direction.

### Non-negotiable grading principle

Performance points are **advisory only**. Faculty may consider them, but the system must never override or replace grades assigned by a faculty member. The project does not require a change to grading authority or college policy.

## 4. Features

| Feature | Description | Workflow relationship |
|---|---|---|
| Student registration and login | Students, teachers and admins have secure accounts; access depends on role | Foundation |
| Four-year academic progress tracking | One permanent record from FE to BE; the record is not reset at semester end | Track |
| Marks / CGPA / attendance dashboard | Shows marks, CGPA and attendance trends in one place | Track |
| Diagnostic quizzes / weak-topic finder | Short subject-wise tests identify specific weak topics | Diagnose |
| AI-based performance prediction | Uses past marks, quiz and activity data to estimate likely future performance | Diagnose / Re-assess |
| At-risk student detection | Flags students who may be heading toward failure or dropout before the semester ends, allowing timely support | Diagnose |
| Daily micro-tasks / AI task generator | Small, personalized work aligned to weak areas and the current syllabus | Assign |
| Personalized course / learning recommendations | Suggests bootcamps, webinars, training programs and courses related to weak areas | Assign |
| Skill-gap analysis | Compares current skills with the requirements of a chosen career and identifies what is missing | Points / Recommend |
| Performance points | Advisory score derived from completed tasks and reassessment results; does not replace grades | Points update |
| Career recommendation | Uses the four-year trend, including strengths and persistent gaps, to suggest a career path | Recommend |
| Student progress reports | Summarizes progress, weak topics, points and suggestions for the student and advisor | Output |
| Teacher / Admin dashboard | Teachers see class-wide weak topics and at-risk students; admins manage users, subjects and data | All steps |

## 5. System Architecture

The source describes a five-layer web application architecture.

### Layer 1 — Users

- Student
- Faculty
- Admin

Each role has its own view.

### Layer 2 — Web Application

- User interface
- Authentication and authorization
- Role-based portals

The interface provides the screens people use. Authentication and role-based access help prevent students from viewing teacher data.

### Layer 3 — Backend Services

- Diagnostic Engine — identifies weak topics
- Opportunity Recommender — recommends bootcamps and webinars
- Performance Points Engine
- Career Path Engine

### Layer 4 — AI Engines

- Diagnostic AI
- Task Generator
- Career Engine

These engines support diagnosis, task generation, predictions and recommendations.

### Layer 5 — PostgreSQL Database

The database stores:
- Four-year records
- Task and quiz data
- Points and career results

The database is the persistent "memory" that enables four-year tracking.

### Architecture flow

Users interact with the web application. The web application calls backend services. Those services use AI engines where appropriate, while the PostgreSQL database stores the records needed to preserve academic history.

## 6. Role-Based Portals and Permissions

### Student — "The Journey"

Students can:
- Take diagnostic quizzes to find weak topics.
- Receive daily micro-tasks generated for their needs.
- View personalized course and learning recommendations.
- View their marks, CGPA and attendance dashboard.
- View performance points and progress reports.
- Receive career recommendations and a skill-gap analysis.

### Faculty / Academic Advisor — "The Intervention"

Faculty can:
- See class-wide weak topics.
- Receive alerts about at-risk students before semester end.
- Read student progress reports.
- View performance points as an advisory indicator.
- Retain full authority over official grading.

### Admin — "The Oversight"

Admins can:
- Manage secure student registration and login.
- Manage subjects, syllabus and quiz content.
- Monitor overall system usage across four-year academic progress tracking.

**Access principle:** The right data must be shown to the right user. Role-based access is a foundational requirement.

## 7. A Student's Four-Year Journey

The record is continuous and must not reset between years.

| Year | Example events |
|---|---|
| FE — First Year | The student joins. Diagnostic quizzes begin. Weak topics such as basic programming logic are identified. Daily tasks begin and the academic record is created. |
| SE — Second Year | A weakness in pointers is identified. The system assigns targeted tasks and a relevant webinar. A reassessment shows partial improvement, and advisory points increase. |
| TE — Third Year | A weakness in memory management is connected to the earlier pointers gap. The system identifies a persistent low-level programming gap that may not be obvious when each semester is considered separately. |
| BE — Final Year | Trends across all four years are combined, including strengths, persistent gaps and points history. The Career Engine suggests a direction, and skill-gap analysis shows what the student could learn before graduation. |

This example is illustrative. Its purpose is to show how the loop connects academic history across all four years.

## 8. Research Framing in the PDF

The PDF presents five recent research papers as supporting individual parts of the system. The proposed contribution is to integrate those parts into one continuous four-year record.

| Paper as named in the PDF | Summary given in the PDF | Feature supported |
|---|---|---|
| **Explainable Few-Shot Knowledge Tracing** — Li, Yu, Ouyang et al. (2025) | Finds weak topics even from limited practice data, using an LLM that explains its reasoning in natural language | Diagnostic quizzes and weak-topic finder |
| **Predictive Analytics for Student Success** — Cao & Mai (2025) | Describes early-warning systems for identifying at-risk students before a course ends; the PDF reports 85–95% accuracy for ensemble models such as Random Forest and Gradient Boosting | Performance prediction and at-risk detection |
| **Bringing Generative AI to Adaptive Learning** — Wen et al. (2024) | Generative AI can create learning content and practice shaped to each learner's gaps | AI daily micro-task generator |
| **A Machine Learning-Based Career Recommendation** — Nayak & Vora (2024) | Predicts career paths from academic and extracurricular data using Random Forest, SVM and KNN | Career recommendation |
| **AI-Driven Career Guidance System** — Bahalkar et al. (2024) | Recommends subjects and careers from student performance and aspirations using predictive modelling and LSTM | Career recommendation and skill-gap analysis |

### Research gap stated by the project

The papers address separate parts of the problem. The project proposes to bring them together into a single system that:
- Treats all four years as one continuous record.
- Closes the loop with daily tasks and reassessment.
- Connects learning gaps with external opportunities.
- Uses the same longitudinal data to inform career recommendations.

**Source fidelity note:** The research summaries and accuracy figure above are reproduced as claims presented in the project PDF; this Markdown document does not independently verify the cited papers or reported accuracy.

## 9. Existing System vs Proposed System

| Aspect | Existing system, as described | Proposed system |
|---|---|---|
| Weak topics | Not diagnosed; only grades stored | Pinpointed through subject-wise quizzes |
| Continuity | Each semester is disconnected | One record from FE to BE |
| Practice and courses | Generic, unrelated practice platforms | Daily tasks and opportunities matched to real gaps |
| Career guidance | One-time self-reported survey | Based on four years of actual performance |
| Role in grading | Grades are the only performance metric described | Advisory points run in parallel; faculty authority is unchanged |

## 10. Advantages

- **Targeted diagnosis:** Pinpoints exact weak topics rather than relying only on low grades.
- **Daily micro-tasks:** Provides small, personalized tasks aligned to each student's gaps.
- **Opportunity matching:** Connects weak areas to relevant bootcamps, webinars and training.
- **Four-year continuity:** Preserves academic history between semesters.
- **Advisory, not authoritative:** Supports faculty without overriding official grades.
- **Evidence-based career guidance:** Uses accumulated academic performance to inform guidance.

## 11. Limitations and Boundaries

The PDF explicitly identifies these limitations:

- Output quality depends on good quiz questions and accurate input data. Poor input can produce poor diagnosis.
- AI predictions and career suggestions are guidance, not guarantees, and must support human judgment.
- Marks and attendance are sensitive student data, so secure login and strict role-based access are essential.
- Students must complete the assigned tasks for tracking and performance points to be meaningful.

### Core boundary

The system must support students and faculty. It must not take over official grading authority.

## 12. Future Enhancements

The PDF identifies these as future enhancements:
- Direct faculty-side integration with existing college LMS/ERP systems.
- Curated API partnerships with premium bootcamp and webinar providers.
- Automated opportunity matching based on real-time longitudinal data.

## 13. Glossary

| Term | Meaning in the PDF |
|---|---|
| FE / SE / TE / BE | First, Second, Third and Final Year of engineering |
| Diagnostic quiz | A short test that finds weak topics rather than giving a final grade |
| Learning analytics | Using student data to understand and improve learning |
| Knowledge tracing | Estimating what a student knows and does not yet know from their answers |
| Longitudinal data | Data collected for the same person over a long time; here, four years |
| NLP | Natural Language Processing: AI that understands and produces human language |

## 14. References Listed in the PDF

1. Li, H., Yu, J., Ouyang, Y., et al. (2025). "Explainable Few-Shot Knowledge Tracing." *Discover Education*, 2, article 34.
2. Cao, W., & Mai, N. T. (2025). "Predictive Analytics for Student Success: AI-Driven Early Warning Systems and Intervention Strategies for Educational Risk Management." *Educational Research and Human Development*, 2(2), 36–48.
3. Wen, Y., et al. (2024). "Bringing Generative AI to Adaptive Learning in Education." arXiv:2402.14601.
4. Nayak, V., & Vora, N. (2024). "A Machine Learning-Based Career Recommendation." *Journal of Trends in Computer Science and Smart Technology*, 6(4).
5. Bahalkar, A., et al. (2024). "AI-Driven Career Guidance System: A Predictive Model for Student Subject Recommendations Based on Academic Performance and Aspirations." Vol. 13, Issue 3.

------------------------------------------------------------------------

## Implementation Guidance Derived Directly from the Source

Use these as requirements when implementing the system:

1. Preserve one academic record across FE, SE, TE and BE.
2. Diagnose weak topics at the topic level, not just by subject marks.
3. Repeat the diagnose → assign → track → reassess → points update → recommend loop each semester.
4. Keep performance points advisory and separate from official grades.
5. Provide different role-based portals for Student, Faculty and Admin.
6. Store academic records, task/quiz data, points and career results in PostgreSQL.
7. Use secure authentication and role-based access because academic data is sensitive.
8. Treat AI predictions and recommendations as guidance rather than guarantees.
9. Match learning opportunities to diagnosed weak areas.
10. Base career guidance on accumulated academic history, strengths and persistent gaps.

These implementation points summarize requirements stated in the PDF; they do not add new product requirements beyond that source.

--- END DOCUMENT ---

IMPLEMENTATION DECISION RECONCILIATION (separate from the original source above):
A later project decision recorded on 2026-11-02 says remediation should be subject-level only, use a threshold below 70%, and assign 10 questions per qualifying exam; older source text above still describes topic-level weak-topic diagnosis. Do not silently rewrite this original requirements document. Treat the later decision as a change requiring explicit reconciliation in the project's decision log and actual implementation.
