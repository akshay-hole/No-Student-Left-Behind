// Printable / downloadable consolidated progress report (GET /students/progress-report).
// The server computes a SHA-256 checksum over the canonical JSON body; we show it on the
// printout and keep the downloaded JSON byte-for-byte as the server sent it.

/* eslint-disable @typescript-eslint/no-explicit-any */
export type ProgressReport = Record<string, any> & {
  generatedAt: string;
  checksum: string;
  checksumAlgorithm: string;
};

const esc = (v: unknown): string =>
  String(v ?? '—')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');

const num = (v: unknown, digits = 2): string =>
  typeof v === 'number' && Number.isFinite(v) ? v.toFixed(digits) : '—';

export function renderProgressReportHtml(r: ProgressReport): string {
  const s = r.student || {};
  const a = r.academics || {};
  const rem = r.remediation || {};
  const re = rem.reassessments || {};
  const pts = r.advisoryPoints || {};

  const semesterRows = (a.semesters || [])
    .map((x: any) => `<tr>
      <td>${esc(x.yearCode)} · Sem ${esc(x.semesterNumber)}</td>
      <td>${esc(x.academicSession)}</td>
      <td>${esc(x.status)}</td>
      <td class="n">${num(x.sgpa)}</td>
      <td class="n">${num(x.cumulativeCgpa)}</td>
      <td class="n">${x.attendancePercentage != null ? num(x.attendancePercentage, 1) + '%' : '—'}</td>
      <td class="n">${esc(x.earnedCredits)}/${esc(x.totalCredits)}</td>
    </tr>`)
    .join('');

  const weakRows = (rem.openWeakTopics || [])
    .map((w: any) => `<tr><td>${esc(w.subject)}</td><td>${esc(w.topic)}</td>
      <td class="n">${w.masteryScore != null ? num(w.masteryScore, 0) + '%' : '—'}</td><td>${esc(w.severity)}</td></tr>`)
    .join('');

  const reSummary = Object.entries(re)
    .filter(([, v]) => typeof v === 'number' || typeof v === 'string')
    .map(([k, v]) => `<li><b>${esc(k.replace(/([A-Z])/g, ' $1').toLowerCase())}:</b> ${esc(v)}</li>`)
    .join('');

  return `<!doctype html><html><head><meta charset="utf-8">
<title>Progress Report – ${esc(s.rollNumber)}</title>
<style>
  body{font-family:Segoe UI,Arial,sans-serif;color:#1E1F20;margin:32px;font-size:12px}
  h1{font-size:20px;margin:0}h2{font-size:14px;margin:22px 0 6px;border-bottom:1px solid #ccc;padding-bottom:3px}
  table{width:100%;border-collapse:collapse;margin-top:4px}th,td{border:1px solid #ddd;padding:4px 6px;text-align:left}
  th{background:#f4f4f2}.n{text-align:right}.muted{color:#737775}.grid{display:grid;grid-template-columns:repeat(3,1fr);gap:6px 18px}
  .foot{margin-top:28px;font-size:10px;color:#555;word-break:break-all}
  @media print{body{margin:12mm}}
</style></head><body>
<h1>Consolidated Progress Report</h1>
<div class="muted">Generated ${esc(new Date(r.generatedAt).toLocaleString())} · Report v${esc(r.reportVersion)}</div>

<h2>Student</h2>
<div class="grid">
  <div><b>Name:</b> ${esc(s.name)}</div><div><b>Roll No:</b> ${esc(s.rollNumber)}</div><div><b>Branch:</b> ${esc(s.branch)}</div>
  <div><b>Year / Sem:</b> ${esc(s.currentYearCode)} / ${esc(s.currentSemester)}</div><div><b>Division:</b> ${esc(s.division)}</div>
  <div><b>Batch:</b> ${esc(s.admissionYear)}–${esc(s.graduationYearExpected)}</div>
</div>

<h2>Academic summary</h2>
<div class="grid">
  <div><b>CGPA:</b> ${num(a.currentCgpa)}</div><div><b>Standing:</b> ${esc(a.academicStanding)}</div>
  <div><b>Credits:</b> ${esc(a.completedDegreeCredits)}/${esc(a.totalDegreeCredits)}</div>
  <div><b>Overall attendance:</b> ${a.overallAttendancePercentage != null ? num(a.overallAttendancePercentage, 1) + '%' : '—'}</div>
</div>
<table><thead><tr><th>Semester</th><th>Session</th><th>Status</th><th class="n">SGPA</th><th class="n">CGPA</th><th class="n">Attendance</th><th class="n">Credits</th></tr></thead>
<tbody>${semesterRows || '<tr><td colspan="7" class="muted">No recorded semesters yet.</td></tr>'}</tbody></table>

<h2>Remediation</h2>
<div><b>Weak topics identified:</b> ${esc(rem.weakTopicsIdentified)} · <b>Resolved:</b> ${esc(rem.weakTopicsResolved)}</div>
${reSummary ? `<ul>${reSummary}</ul>` : ''}
<table><thead><tr><th>Subject</th><th>Open weak topic</th><th class="n">Mastery</th><th>Severity</th></tr></thead>
<tbody>${weakRows || '<tr><td colspan="4" class="muted">No open weak topics.</td></tr>'}</tbody></table>

<h2>Advisory points</h2>
<div>Balance <b>${esc(pts.currentBalance)}</b> · Credited ${esc(pts.totalCredited)} · Debited ${esc(pts.totalDebited)} · ${esc(pts.ledgerEntries)} ledger entries</div>
<div class="muted">${esc(pts.note)}</div>

<div class="foot">Integrity checksum (${esc(r.checksumAlgorithm)} of the report body, sorted-key JSON, excluding checksum fields):<br>${esc(r.checksum)}</div>
</body></html>`;
}

export function downloadReportJson(r: ProgressReport, rawJson: string) {
  const blob = new Blob([rawJson], { type: 'application/json' });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = `progress-report-${r.student?.rollNumber || 'student'}-${String(r.generatedAt).slice(0, 10)}.json`;
  link.click();
  URL.revokeObjectURL(url);
}
