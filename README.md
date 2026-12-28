# No Student Left Behind

### A Four-Year AI-Assisted Academic Progress Tracking & Career Guidance System

## 1. Project Overview & The Central Problem

An engineering degree spans four years (First Year / **FE**, Second Year / **SE**, Third Year / **TE**, and Final Year / **BE**), but institutional academic memory often lasts only a single semester.

### The Central Problem: "Academic Amnesia"
- In traditional collegiate workflows, a student's weak topics are known to one professor for one semester. When that term concludes, that knowledge is discarded.
- **Illustrative Example:** A student struggles with basic pointer mechanics in Second Year (SE) and memory allocation in Third Year (TE). Both are symptoms of a foundational low-level programming deficit. Without a continuous longitudinal record connecting performance across years, the persistent gap remains invisible and the student continues to receive generic advice until final-year backlog occurs.

### The Solution: Continuous Longitudinal Academic Memory
**No Student Left Behind** provides an institutional memory that persists across all four years, repeating a continuous six-step learning-improvement loop every semester:

```
[ Step 1: Diagnose ]  ──> Pinpoint exact weak topics via subject diagnostic quizzes
         │
[ Step 2: Assign ]    ──> AI-generated daily micro-tasks & curated learning opportunities
         │
[ Step 3: Track ]     ──> Record task completion & verified study hours
         │
[ Step 4: Re-assess ] ──> Retest weak topics to calculate delta improvement & growth
         │
[ Step 5: Points ]    ──> Award transparent advisory performance points (Non-grade)
         │
[ Step 6: Recommend ] ──> Synthesize 4-year longitudinal trends for BE career guidance
```

> **Non-Negotiable Academic Principle:** Performance points are **strictly advisory indicators**. The system **never overrides or replaces official grades** entered by faculty members.

---

## 2. Roles and workflows

| Role | Workflows |
| --- | --- |
| Student | Check attendance, semester history and feedback. Complete remedial tasks and reassessments and review career guidance. |
| Faculty | Record marks and attendance by assigned subject and division. Review corrections, monitor risk and verify work. |
| Department administrator | Manage staff, students and academic catalogs within assigned departments. |
| Administrator | Oversee institutional settings, accounts, assessment schemes and audit records. |

## 3. Architecture

The frontend uses React 19, TypeScript, Vite, Tailwind, Recharts and Axios. The Java 21 backend uses Spring Boot 3.3.4, Spring Security, Spring Data JPA and PostgreSQL with Hibernate schema updates. The API runs under `/api/v1`. Career guidance uses recorded coursework through the current semester and supports [automatic Gemini and Groq routing](docs/SETUP_AND_RUN_GUIDE.md#ai-routing) with a local fallback.

## 4. Run locally

Follow the [setup and verification guide](docs/SETUP_AND_RUN_GUIDE.md) to configure PostgreSQL and the JWT secret. Use a separate database for demo data. Seeding is off by default.

- In `backend`, run `./gradlew bootRun` or `.\gradlew.bat bootRun` on Windows.
- In `frontend`, run `npm ci` and `npm run dev`. Open [localhost:5173](http://localhost:5173).

## 5. Documentation

See the [fix tracker](docs/FIX_TRACKER.md), [grading rules](docs/ASSESSMENT_RULES_AND_GRADE_CALCULATION.md), [permissions](docs/ROLE_PERMISSION_MATRIX.md), [API contracts](docs/API_CONTRACTS.md) and [project documentation](docs/). Planning documents describe some features beyond the current implementation.

## 6. Academic References

The conceptual framing of this platform integrates five foundational educational data-mining and learning-analytics studies:

1. **Explainable Few-Shot Knowledge Tracing** — Li, H., Yu, J., Ouyang, Y., et al. (2025). *Discover Education*, 2, article 34.
2. **Predictive Analytics for Student Success** — Cao, W., & Mai, N. T. (2025). *Educational Research and Human Development*, 2(2), 36–48.
3. **Bringing Generative AI to Adaptive Learning in Education** — Wen, Y., et al. (2024). *arXiv:2402.14601*.
4. **A Machine Learning-Based Career Recommendation** — Nayak, V., & Vora, N. (2024). *Journal of Trends in Computer Science and Smart Technology*, 6(4).
5. **AI-Driven Career Guidance System** — Bahalkar, A., et al. (2024). *Vol. 13, Issue 3*.

---

## 7. Project Team

* **Nitisha Mandar Naigaonkar**
* **Kushal Madhukar Mohane**
* **Srushti Vinayak Mogal**
* **Madhuri Bhagwan Shinde**

*Domain: Artificial Intelligence in Education (Learning Analytics & NLP)*  
*Institution: Jawahar Institute of Technology (JIT)*
