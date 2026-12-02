import yaml, psycopg2

with open('backend/src/main/resources/application.yaml') as f:
    cfg = yaml.safe_load(f)
url = cfg['spring']['datasource']['url'].replace('jdbc:', '')
conn = psycopg2.connect(url)
cur = conn.cursor()
cur.execute("""
    SELECT s.id, s.code, s.name, sc.id, sc.status, sc.total_max_marks, ac.component_code, ac.display_name, ac.max_raw_marks
    FROM subjects s
    LEFT JOIN assessment_schemes sc ON sc.subject_id = s.id
    LEFT JOIN assessment_components ac ON ac.scheme_id = sc.id
    WHERE s.code = 'CS502'
""")
rows = cur.fetchall()
print(f"Total rows: {len(rows)}")
for r in rows:
    print(r)

cur.execute("""
    SELECT sp.id, u.username, eas.subject_id, eas.exam_type, eas.max_marks, eas.obtained_marks, eas.percentage
    FROM student_profiles sp
    JOIN users u ON sp.user_id = u.id
    LEFT JOIN exam_assessment_scores eas ON eas.student_profile_id = sp.id
    WHERE u.username = 'ananya_s'
""")
scores = cur.fetchall()
print(f"\nAnanya scores count: {len(scores)}")
for s in scores[:10]:
    print(s)
conn.close()

