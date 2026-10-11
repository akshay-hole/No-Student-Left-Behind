# No Student Left Behind

## A Four-Year AI-Assisted Academic Progress Tracking & Career Guidance System

### Plain-Language Project Explanation --- Source of Truth

> Source: `No_Student_Left_Behind_Explained.pdf`\
> Purpose: Provide an implementation-agent-friendly Markdown version of
> the second PDF. This document follows the PDF's plain-language
> explanation and organization. It is not a replacement for the first,
> more technical project reference.

------------------------------------------------------------------------

## Project Team

The source PDF lists these team members:

1.  Nitisha Mandar Naigaonkar
2.  Kushal Madhukar Mohane
3.  Srushti Vinayak Mogal
4.  Madhuri Bhagwan Shinde

## Domain

**Artificial Intelligence in Education (Learning Analytics & NLP)**

## Contents

1.  The problem
2.  The big idea
3.  Features in plain words
4.  System architecture
5.  Who uses what
6.  A student's four-year story
7.  What the research says
8.  Existing system vs proposed system
9.  Advantages, limits and future work
10. Glossary

------------------------------------------------------------------------

## 1. The Problem: Students' History Gets Forgotten

An engineering degree has four years: - FE --- First Year - SE ---
Second Year - TE --- Third Year - BE --- Final Year

In many college workflows, a student's weak topics are known to one
teacher for one semester. When that semester ends, this knowledge may be
lost.

### Example from the PDF

A student struggles with pointers in Second Year, then with memory
management in Third Year. Both can indicate a broader gap in low-level
programming concepts. If the information is not connected across years,
the persistent weakness may not be noticed and the student may keep
receiving generic advice.

### Existing tools and what is missing

  -----------------------------------------------------------------------
  Tool today              What it does            What is missing
  ----------------------- ----------------------- -----------------------
  University LMS (Moodle  Stores grades and       Does not find which
  / Google Classroom)     attendance              topic is weak

  LeetCode / HackerRank   Provides practice       Not linked to the
                          problems                student's real syllabus
                                                  gaps

  Coursera / Udemy        Provides online courses Recommends generically
                                                  rather than from
                                                  diagnosed gaps

  One-time career survey  Asks about student      Ignores four years of
                          interests               actual performance
  -----------------------------------------------------------------------

**Problem summary:** Each tool addresses one part of the process. The
project proposes one system that remembers the student's progress across
all four years.

## 2. The Big Idea: One Loop, Repeated for Four Years

The system uses the same loop every semester, repeated across FE → SE →
TE → BE.

### Step 1 --- Diagnose

A short subject-wise quiz finds exact weak topics, not only a low mark.

### Step 2 --- Assign

AI suggests small daily tasks---such as a coding problem, short reading
or focused drill---matched to the student's weak topics and current
syllabus. The system also suggests bootcamps, webinars and training
related to those weak topics.

### Step 3 --- Track

The system records whether the student completed the assigned work.

### Step 4 --- Re-assess

The system tests the weak topic again to see whether it improved.

### Step 5 --- Points update

Task completion and retest results become performance points.

### Step 6 --- Recommend

By Final Year, four years of trends are used to suggest a career
direction.

### Important rule

Performance points are **advisory only**. Faculty may consider them, but
the system must never override or replace grades assigned by faculty. No
change to grading authority or college policy is required.

## 3. Features Explained in Plain Words

  -----------------------------------------------------------------------
  Feature                 Meaning                 Workflow step
  ----------------------- ----------------------- -----------------------
  Student registration /  Students, teachers and  Foundation
  login                   admins get secure       
                          accounts; access        
                          depends on role         

  Four-year academic      One permanent record    Track
  progress tracking       from FE to BE; it is    
                          not reset at semester   
                          end                     

  Marks / CGPA /          One screen for marks,   Track
  attendance dashboard    CGPA and attendance     
                          trends                  

  Diagnostic quizzes /    Short subject quizzes   Diagnose
  weak-topic finder       identify specific weak  
                          topics                  

  AI-based performance    Uses past marks, quiz   Diagnose / Re-assess
  prediction              and activity data to    
                          estimate likely future  
                          performance             

  At-risk student         Flags students who may  Diagnose
  detection               be heading toward       
                          failure or dropout      
                          before semester end so  
                          support can arrive in   
                          time                    

  Daily micro-tasks / AI  Small personalized      Assign
  task generator          tasks based on weak     
                          topics and current      
                          syllabus                

  Personalized course /   Suggests relevant       Assign
  learning                bootcamps, webinars,    
  recommendations         training programs and   
                          courses                 

  Skill-gap analysis      Compares current skills Points / Recommend
                          with requirements of a  
                          chosen career and shows 
                          what is missing         

  Performance points      Advisory score from     Points update
                          completed tasks and     
                          retest results; never   
                          replaces grades         

  Career recommendation   Uses four-year          Recommend
                          strengths and           
                          persistent gaps to      
                          suggest a career path   

  Student progress        Summarizes progress,    Output
  reports                 weak topics, points and 
                          suggestions for the     
                          student and advisor     

  Teacher / Admin         Teachers see class-wide All steps
  dashboard               weak topics and at-risk 
                          students; admins manage 
                          users, subjects and     
                          data                    
  -----------------------------------------------------------------------

## 4. System Architecture: How the Pieces Fit Together

The PDF describes a web application with five layers.

### Layer 1 --- Users

-   Student
-   Faculty
-   Admin

### Layer 2 --- Web Application

-   User interface
-   Authentication and authorization
-   Role-based portals

Students must not be able to see teacher data or records they are not
authorized to access.

### Layer 3 --- Backend Services

-   **Diagnostic Engine:** Finds weak topics.
-   **Opportunity Recommender:** Suggests bootcamps and webinars.
-   **Performance Points Engine:** Calculates advisory points.
-   **Career Path Engine:** Produces career-path suggestions.

### Layer 4 --- AI Engines

-   Diagnostic AI
-   Task Generator
-   Career Engine

These engines support predictions, task generation and recommendations.

### Layer 5 --- PostgreSQL Database

Stores: - Four-year records - Task and quiz data - Points and career
results

The database provides the persistent memory required for four-year
tracking.

### Architecture flow

A person uses the website. The website communicates with backend
services. The services use AI engines where needed, while the PostgreSQL
database stores the records that preserve the student's history.

## 5. Who Uses What

### Student

-   Takes diagnostic quizzes.
-   Gets daily tasks.
-   Sees personal marks, CGPA and attendance.
-   Sees bootcamps, webinars and course suggestions.
-   Sees performance points and progress reports.
-   Receives career recommendations and a skill-gap view.

### Faculty / Academic Advisor

-   Sees class-wide weak topics.
-   Sees at-risk student alerts.
-   Reads student progress reports.
-   Views performance points as an advisory indicator.
-   Retains full authority over official grading.

### Admin

-   Manages user accounts and roles.
-   Manages subjects, syllabus and quiz content.
-   Oversees four-year records.
-   Monitors overall system use.

### Intended users and settings

The source identifies: - Engineering colleges and universities needing
consistent tracking across all four years. - Faculty and academic
advisors seeking evidence-based indicators alongside traditional
grading. - Students needing targeted daily tasks, relevant learning
opportunities and career direction by graduation.

## 6. A Student's Four-Year Story

The PDF gives an illustrative journey in which one continuous record is
retained across all years.

  -----------------------------------------------------------------------
  Year                                Example
  ----------------------------------- -----------------------------------
  FE --- First Year                   Diagnostic quizzes identify a
                                      weakness such as basic programming
                                      logic. Daily tasks begin and the
                                      record is created.

  SE --- Second Year                  Pointers are identified as a weak
                                      topic. Targeted tasks and a
                                      relevant webinar are assigned. A
                                      retest shows partial improvement
                                      and points increase.

  TE --- Third Year                   Memory management is weak. The
                                      system connects it to the earlier
                                      pointers gap and identifies a
                                      persistent low-level programming
                                      gap.

  BE --- Final Year                   Four years of trends, strengths,
                                      persistent gaps and points history
                                      inform a career suggestion.
                                      Skill-gap analysis shows what the
                                      student could learn before
                                      graduation.
  -----------------------------------------------------------------------

This is an illustrative example, not a claim about a real student's
results.

## 7. What the Research Says

The PDF presents five papers as supporting different parts of the
project. Its stated contribution is to combine these parts in a
continuous four-year system.

  -----------------------------------------------------------------------
  Paper listed in the PDF Plain-language summary  Feature supported
                          in the PDF              
  ----------------------- ----------------------- -----------------------
  **Explainable Few-Shot  Uses an LLM to identify Diagnostic quizzes and
  Knowledge Tracing** --- weak topics from        weak-topic finder
  Li, Yu, Ouyang et       limited practice data   
  al. (2025)              and explain its         
                          reasoning in natural    
                          language                

  **Predictive Analytics  Describes early-warning Performance prediction
  for Student Success**   systems that identify   and at-risk detection
  --- Cao & Mai (2025)    at-risk students before 
                          a course ends; the PDF  
                          reports 85--95%         
                          accuracy for ensemble   
                          models such as Random   
                          Forest and Gradient     
                          Boosting                

  **Bringing Generative   Generative AI creates   Daily micro-task
  AI to Adaptive          learning content and    generator
  Learning** --- Wen et   practice tailored to    
  al. (2024)              learner gaps            

  **A Machine             Predicts career paths   Career recommendation
  Learning-Based Career   from academic and       
  Recommendation** ---    extracurricular data    
  Nayak & Vora (2024)     using Random Forest,    
                          SVM and KNN             

  **AI-Driven Career      Recommends subjects and Career recommendation
  Guidance System** ---   careers from            and skill-gap analysis
  Bahalkar et al. (2024)  performance and         
                          aspirations using       
                          predictive modelling    
                          and LSTM                
  -----------------------------------------------------------------------

### Research gap described by the PDF

The papers each solve one part. The project aims to combine them in one
system that: - Treats all four years as one continuous record. - Closes
the learning loop with daily tasks and reassessment. - Connects learning
gaps with external opportunities. - Produces career recommendations
based on the same longitudinal record.

**Source fidelity note:** Research descriptions and the accuracy figure
above reflect claims in the PDF. This Markdown file does not
independently verify the cited studies or their results.

## 8. Existing System vs Proposed System

  -----------------------------------------------------------------------
  Aspect                  Existing system         Proposed system
  ----------------------- ----------------------- -----------------------
  Weak topics             Not diagnosed; only     Identified through
                          grades stored           subject-wise quizzes

  Continuity              Semesters are           One continuous FE-to-BE
                          disconnected            record

  Practice and courses    Generic, unrelated      Daily tasks and
                          platforms               opportunities matched
                                                  to real gaps

  Career guidance         One-time self-reported  Based on four years of
                          survey                  actual performance

  Role in grading         Grades only             Advisory points;
                                                  faculty authority
                                                  unchanged
  -----------------------------------------------------------------------

## 9. Advantages, Limits and Future Work

### Advantages

-   Targeted diagnosis identifies exact weak topics.
-   Daily micro-tasks provide small, personalized learning activities.
-   Opportunity matching connects weak areas to bootcamps, webinars and
    training.
-   Four-year continuity preserves history between semesters.
-   Advisory points support faculty without overriding them.
-   Career guidance uses accumulated performance evidence.

### Limitations

-   Quality depends on good quiz questions and accurate data.
-   Predictions and career suggestions are guidance, not guarantees;
    human judgment remains important.
-   Marks and attendance are sensitive, so secure login and role-based
    access are essential.
-   Students must complete tasks for tracking and points to be
    meaningful.

### Current phase described in the PDF

The present phase covers: - System architecture - Database design - An
interactive prototype for diagnostics, task assignment, performance
points and career recommendation

### Future enhancements

-   Direct faculty-side integration with existing college systems.
-   Curated partnerships with bootcamp and webinar providers.

## 10. Glossary

  -----------------------------------------------------------------------
  Term                                Meaning
  ----------------------------------- -----------------------------------
  FE / SE / TE / BE                   First, Second, Third and Final Year
                                      of engineering

  Diagnostic quiz                     A short test that finds weak topics
                                      rather than giving a final grade

  Learning analytics                  Using student data to understand
                                      and improve learning

  Knowledge tracing                   Estimating what a student knows and
                                      does not yet know from their
                                      answers

  Longitudinal data                   Data collected for the same person
                                      over a long period; here, four
                                      years

  NLP                                 Natural Language Processing: AI
                                      that understands and produces human
                                      language
  -----------------------------------------------------------------------

## References Listed in the PDF

1.  Li, H., Yu, J., Ouyang, Y., et al. (2025). "Explainable Few-Shot
    Knowledge Tracing." *Discover Education*, 2, article 34.
2.  Cao, W., & Mai, N. T. (2025). "Predictive Analytics for Student
    Success: AI-Driven Early Warning Systems and Intervention Strategies
    for Educational Risk Management." *Educational Research and Human
    Development*, 2(2), 36--48.
3.  Wen, Y., et al. (2024). "Bringing Generative AI to Adaptive Learning
    in Education." arXiv:2402.14601.
4.  Nayak, V., & Vora, N. (2024). "A Machine Learning-Based Career
    Recommendation." *Journal of Trends in Computer Science and Smart
    Technology*, 6(4).
5.  Bahalkar, A., et al. (2024). "AI-Driven Career Guidance System: A
    Predictive Model for Student Subject Recommendations Based on
    Academic Performance and Aspirations." Vol. 13, Issue 3.

------------------------------------------------------------------------

## Implementation Agent Instructions

Use this document as the plain-language requirements reference for the
project.

1.  Preserve the continuous academic record from FE through BE.
2.  Implement the six-step loop: diagnose, assign, track, reassess,
    update advisory points, recommend.
3.  Diagnose topic-level gaps rather than relying only on overall marks.
4.  Keep advisory points separate from official grades.
5.  Provide Student, Faculty and Admin experiences with appropriate
    permissions.
6.  Store long-term academic history, quiz/task data, points and career
    results in PostgreSQL.
7.  Secure marks and attendance with authentication and role-based
    access.
8.  Present AI predictions and career suggestions as guidance, not
    guarantees.
9.  Connect learning recommendations to diagnosed weak areas.
10. Treat the four-year example as illustrative rather than real student
    data.

If an implementation detail is not specified in this source, mark it as
an engineering decision. Do not attribute assumptions or newly added
features to the PDF.
