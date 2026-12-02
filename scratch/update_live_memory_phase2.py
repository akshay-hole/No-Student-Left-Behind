import json
from datetime import datetime, timezone

path = "live_memory.json"
with open(path, "r", encoding="utf-8") as f:
    data = json.load(f)

new_artifact = {
    "timestamp": datetime.now(timezone.utc).isoformat(),
    "artifact": "Student Academic Identity, Null-Safety & Marks Visibility Resolution",
    "status": "COMPLETED",
    "description": "Resolved white-screen crash in StudentExamAssessmentsView by eliminating unhandled null toFixed() calls. Resolved 'Pending / 25' root cause: connected DataInitializerServiceImpl startup to seedHistoricalExamScoresIfEmpty() and ensured student Ananya's authentic 4-year marks are seeded into PostgreSQL. Replaced fabricated 'Pending / 25' with standardized NOT_RECORDED badges and replaced fake '85%' attendance fallbacks with genuine em dash ('—'). Enriched FacultyExamTracker with live attendance, enrollment validation, and student academic identity without default fallbacks. Both frontend and backend compile cleanly with zero errors."
}

data["antigravity_artifacts"].append(new_artifact)

with open(path, "w", encoding="utf-8") as f:
    json.dump(data, f, indent=2)

print("Updated live_memory.json successfully!")

