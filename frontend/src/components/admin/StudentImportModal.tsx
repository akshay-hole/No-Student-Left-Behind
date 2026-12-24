import React, { useRef, useState } from 'react';
import {
  X,
  Upload,
  FileSpreadsheet,
  Download,
  Loader2,
  CheckCircle2,
  AlertTriangle,
  ShieldAlert,
  KeyRound,
} from 'lucide-react';
import apiClient, { getApiErrorMessage } from '../../services/apiClient';
import { useAuth } from '../../context/AuthContext';
import { useConfirm } from '../ui/ConfirmDialog';

interface ImportRow {
  line: number;
  name: string | null;
  email: string | null;
  rollNumber: string | null;
  department: string | null;
  yearCode: string | null;
  semester: number | null;
  division: string | null;
  username: string | null;
  errors: string[];
}

interface ImportCredential {
  rollNumber: string;
  name: string;
  email: string;
  username: string;
  temporaryPassword: string;
}

interface ImportResult {
  dryRun: boolean;
  totalRows: number;
  validRows: number;
  errorRows: number;
  imported: number;
  fileErrors?: string[] | null;
  rows?: ImportRow[] | null;
  credentials?: ImportCredential[] | null;
}

interface StudentImportModalProps {
  isOpen: boolean;
  onClose: () => void;
  onImported: (count: number) => void;
}

const MAX_ROWS = 500;
const MAX_BYTES = 500_000;
const TEMPLATE_HEADER = 'first_name,last_name,email,roll_number,department,year,semester,division,admission_year';

const csvCell = (v: string | number | null | undefined) => {
  const s = v == null ? '' : String(v);
  return /[",\r\n]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s;
};

const downloadText = (filename: string, text: string) => {
  const blob = new Blob([text], { type: 'text/csv;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
};

/**
 * Bulk student enrolment from a CSV file (FR-ADM-03).
 * Step 1 validates every row on the server without saving anything; step 2 imports all rows
 * or none. Temporary passwords are shown once, here, and must be changed at first sign-in.
 */
export const StudentImportModal: React.FC<StudentImportModalProps> = ({ isOpen, onClose, onImported }) => {
  const { user } = useAuth();
  const confirm = useConfirm();
  const fileInput = useRef<HTMLInputElement>(null);
  const [csv, setCsv] = useState('');
  const [fileName, setFileName] = useState<string | null>(null);
  const [validatedCsv, setValidatedCsv] = useState<string | null>(null);
  const [preview, setPreview] = useState<ImportResult | null>(null);
  const [result, setResult] = useState<ImportResult | null>(null);
  const [busy, setBusy] = useState<'validate' | 'import' | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [onlyErrors, setOnlyErrors] = useState(false);
  const [downloaded, setDownloaded] = useState(false);

  if (!isOpen) return null;

  const reset = () => {
    setCsv('');
    setFileName(null);
    setValidatedCsv(null);
    setPreview(null);
    setResult(null);
    setError(null);
    setOnlyErrors(false);
    setDownloaded(false);
    if (fileInput.current) fileInput.current.value = '';
  };

  const close = async () => {
    if (result?.credentials?.length && !downloaded) {
      const ok = await confirm({
        title: 'Close without downloading the passwords?',
        description: 'The temporary passwords of the imported students will not be shown again.',
        confirmLabel: 'Close anyway',
        cancelLabel: 'Keep open',
        tone: 'danger',
      });
      if (!ok) return;
    }
    const imported = result?.imported ?? 0;
    reset();
    onClose();
    if (imported > 0) onImported(imported);
  };

  const downloadTemplate = () => {
    const dept = user?.role === 'DEPT_ADMIN' && user.department ? user.department : 'Computer Engineering';
    const sample = ['Asha', 'Patil', 'asha.patil@example.edu', '24COMP001', dept, 'SE', '3', 'A', ''].map(csvCell).join(',');
    downloadText('student-import-template.csv', `${TEMPLATE_HEADER}\n${sample}\n`);
  };

  const onFile = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const f = e.target.files?.[0];
    if (!f) return;
    setError(null);
    if (f.size > MAX_BYTES) {
      setError(`The file is too large (${Math.round(f.size / 1024)} KB). Keep it under ${MAX_BYTES / 1000} KB, at most ${MAX_ROWS} students.`);
      return;
    }
    const text = await f.text();
    setFileName(f.name);
    setCsv(text);
    setPreview(null);
    setValidatedCsv(null);
  };

  const send = async (dryRun: boolean) => {
    setBusy(dryRun ? 'validate' : 'import');
    setError(null);
    try {
      const res = await apiClient.post<ImportResult>('/admin/students/import', { csv, dryRun }, { timeout: 180000 });
      if (dryRun) {
        setPreview(res.data);
        setValidatedCsv(csv);
        setOnlyErrors(res.data.errorRows > 0);
      } else if (res.data.imported > 0) {
        setResult(res.data);
      } else {
        // Something changed between validation and import (e.g. a roll number was taken meanwhile).
        setPreview(res.data);
        setValidatedCsv(csv);
        setOnlyErrors(true);
        setError('Nothing was imported. Fix the rows below and validate again.');
      }
    } catch (err) {
      setError(getApiErrorMessage(err, dryRun ? 'Could not validate the file.' : 'The import failed. Nothing was saved.'));
    } finally {
      setBusy(null);
    }
  };

  const downloadCredentials = () => {
    if (!result?.credentials) return;
    const lines = [
      'roll_number,name,email,username,temporary_password',
      ...result.credentials.map((c) => [c.rollNumber, c.name, c.email, c.username, c.temporaryPassword].map(csvCell).join(',')),
    ];
    const stamp = new Date().toISOString().slice(0, 10);
    downloadText(`student-credentials-${stamp}.csv`, lines.join('\n') + '\n');
    setDownloaded(true);
  };

  const fileErrors = preview?.fileErrors ?? [];
  const rows = preview?.rows ?? [];
  const shownRows = onlyErrors ? rows.filter((r) => r.errors.length > 0) : rows;
  const stale = preview != null && validatedCsv !== csv;
  const canImport = !!preview && !stale && fileErrors.length === 0 && preview.totalRows > 0
    && preview.errorRows === 0 && preview.validRows === preview.totalRows && busy == null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/40 backdrop-blur-xs animate-in fade-in nslb-overlay">
      <div className="bg-white rounded-2xl max-w-5xl w-full max-h-[92vh] flex flex-col border border-[#E2E2DE] shadow-xl overflow-hidden" role="dialog" aria-modal="true" aria-labelledby="student-import-title">
        {/* Header */}
        <div className="p-4 sm:p-5 border-b border-[#E2E2DE] flex items-center justify-between bg-[#F7F7F4]/70 shrink-0">
          <div className="flex items-center gap-2">
            <span className="p-1.5 rounded-lg bg-jit-red-light text-jit-red">
              <FileSpreadsheet className="w-4 h-4" />
            </span>
            <div>
              <h3 id="student-import-title" className="text-sm font-bold text-[#1E1F20] font-heading">Import students from CSV</h3>
              <p className="text-[11px] text-[#737775]">
                {user?.role === 'DEPT_ADMIN'
                  ? `Only students of ${user.department || 'your department'} can be imported.`
                  : `Up to ${MAX_ROWS} students per file · all rows are imported or none.`}
              </p>
            </div>
          </div>
          <button onClick={close} disabled={busy === 'import'} className="p-1.5 rounded-lg hover:bg-[#E5E5E2] text-[#737775] disabled:opacity-40" aria-label="Close">
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="p-5 space-y-4 text-xs overflow-y-auto">
          {error && (
            <div className="p-3 bg-jit-red-light border border-jit-red/30 text-jit-red rounded-lg font-medium flex items-start gap-2">
              <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5" /> <span>{error}</span>
            </div>
          )}

          {result ? (
            /* ---------- Step 3: imported, show credentials once ---------- */
            <div className="space-y-4">
              <div className="p-4 rounded-xl bg-academic-green-light/50 border border-academic-green/30 flex items-start gap-3">
                <CheckCircle2 className="w-5 h-5 text-academic-green-dark shrink-0" />
                <div>
                  <div className="text-sm font-bold text-academic-green-dark">{result.imported} students imported</div>
                  <div className="text-[11px] text-[#454746] mt-0.5">
                    Each account must set its own password at first sign-in. Advisory points start at 0.
                  </div>
                </div>
              </div>

              <div className="p-3.5 rounded-xl bg-amber-50 border border-amber-200 text-amber-900 flex items-start gap-2.5">
                <ShieldAlert className="w-4 h-4 shrink-0 mt-0.5" />
                <div>
                  <b>Temporary passwords are shown only now.</b> They are not stored in readable form and cannot be
                  shown again. Download the file, share each student's details with that student privately, then delete
                  the file. Do not post it to a group or shared drive.
                </div>
              </div>

              <div className="flex flex-wrap items-center gap-2">
                <button onClick={downloadCredentials} className="px-4 py-2 rounded-lg bg-jit-red hover:bg-jit-red-hover text-white font-semibold flex items-center gap-1.5">
                  <Download className="w-3.5 h-3.5" /> Download credentials CSV
                </button>
                {downloaded && <span className="text-academic-green-dark flex items-center gap-1"><CheckCircle2 className="w-3.5 h-3.5" /> Downloaded</span>}
              </div>

              <div className="border border-[#E2E2DE] rounded-xl overflow-hidden">
                <div className="max-h-[40vh] overflow-auto">
                  <table className="w-full text-xs">
                    <thead className="bg-[#F7F7F4] text-[#737775] uppercase text-[10px] tracking-wider sticky top-0">
                      <tr>
                        <th className="text-left px-3 py-2">Roll no.</th>
                        <th className="text-left px-3 py-2">Name</th>
                        <th className="text-left px-3 py-2">Username</th>
                        <th className="text-left px-3 py-2">Temporary password</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-[#EFEFEC]">
                      {(result.credentials ?? []).map((c) => (
                        <tr key={c.username}>
                          <td className="px-3 py-1.5 font-mono">{c.rollNumber}</td>
                          <td className="px-3 py-1.5">{c.name}</td>
                          <td className="px-3 py-1.5 font-mono">{c.username}</td>
                          <td className="px-3 py-1.5 font-mono flex items-center gap-1.5"><KeyRound className="w-3 h-3 text-[#737775]" />{c.temporaryPassword}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            </div>
          ) : (
            <>
              {/* ---------- Step 1: choose file ---------- */}
              <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
                <div className="md:col-span-2 p-3.5 rounded-xl border border-[#E2E2DE] bg-[#F7F7F4]/60 space-y-1.5 text-[11px] text-[#454746]">
                  <div className="font-bold text-[#1E1F20] text-xs">File format</div>
                  <p>
                    Required columns: <code>first_name</code>, <code>email</code>, <code>roll_number</code>,{' '}
                    <code>department</code> (name or code), <code>year</code> (FE/SE/TE/BE or 1–4), <code>semester</code>.
                  </p>
                  <p>
                    Optional: <code>last_name</code>, <code>division</code> (default A), <code>admission_year</code>
                    {' '}(worked out from the year if blank), <code>username</code> (default: roll number).
                  </p>
                  <p>Emails, roll numbers and usernames must be new. Each student gets a random temporary password.</p>
                </div>
                <div className="flex flex-col gap-2">
                  <button onClick={downloadTemplate} className="px-3 py-2 rounded-lg border border-[#E2E2DE] hover:bg-[#F7F7F4] font-semibold flex items-center justify-center gap-1.5">
                    <Download className="w-3.5 h-3.5" /> Download template
                  </button>
                  <button onClick={() => fileInput.current?.click()} className="px-3 py-2 rounded-lg bg-[#1E1F20] hover:bg-black text-white font-semibold flex items-center justify-center gap-1.5">
                    <Upload className="w-3.5 h-3.5" /> Choose CSV file
                  </button>
                  <input ref={fileInput} type="file" accept=".csv,text/csv" className="hidden" onChange={onFile} />
                  {fileName && <span className="text-[11px] text-[#737775] truncate" title={fileName}>{fileName}</span>}
                </div>
              </div>

              <label className="block">
                <span className="block font-medium text-[#454746] mb-1">…or paste the CSV here</span>
                <textarea
                  value={csv}
                  onChange={(e) => { setCsv(e.target.value); setFileName(null); }}
                  rows={6}
                  spellCheck={false}
                  placeholder={`${TEMPLATE_HEADER}\nAsha,Patil,asha.patil@example.edu,24COMP001,COMP,SE,3,A,`}
                  className="w-full px-3 py-2 font-mono text-[11px] border border-[#E2E2DE] rounded-lg focus:outline-none focus:border-[#C8C8C4]"
                />
              </label>

              {/* ---------- Step 2: validation report ---------- */}
              {preview && (
                <div className="space-y-3">
                  {stale && (
                    <div className="p-2.5 rounded-lg bg-amber-50 border border-amber-200 text-amber-900">
                      The file changed after it was checked. Validate again before importing.
                    </div>
                  )}
                  {fileErrors.length > 0 ? (
                    <div className="p-3 rounded-lg bg-jit-red-light border border-jit-red/30 text-jit-red space-y-1">
                      {fileErrors.map((m) => <div key={m} className="flex items-start gap-1.5"><AlertTriangle className="w-3.5 h-3.5 shrink-0 mt-0.5" />{m}</div>)}
                    </div>
                  ) : (
                    <div className="flex flex-wrap items-center gap-2">
                      <Pill tone="neutral" label={`${preview.totalRows} rows`} />
                      <Pill tone="good" label={`${preview.validRows} ready`} />
                      <Pill tone={preview.errorRows > 0 ? 'bad' : 'neutral'} label={`${preview.errorRows} with problems`} />
                      {preview.errorRows > 0 && (
                        <label className="ml-auto flex items-center gap-1.5 cursor-pointer">
                          <input type="checkbox" checked={onlyErrors} onChange={(e) => setOnlyErrors(e.target.checked)} className="accent-[#A51E17]" />
                          Show only rows with problems
                        </label>
                      )}
                    </div>
                  )}

                  {rows.length > 0 && (
                    <div className="border border-[#E2E2DE] rounded-xl overflow-hidden">
                      <div className="max-h-[38vh] overflow-auto">
                        <table className="w-full text-xs">
                          <thead className="bg-[#F7F7F4] text-[#737775] uppercase text-[10px] tracking-wider sticky top-0">
                            <tr>
                              <th className="text-left px-3 py-2">Line</th>
                              <th className="text-left px-3 py-2">Roll no.</th>
                              <th className="text-left px-3 py-2">Name</th>
                              <th className="text-left px-3 py-2">Email</th>
                              <th className="text-left px-3 py-2">Department</th>
                              <th className="text-left px-3 py-2">Class</th>
                              <th className="text-left px-3 py-2">Username</th>
                              <th className="text-left px-3 py-2">Status</th>
                            </tr>
                          </thead>
                          <tbody className="divide-y divide-[#EFEFEC]">
                            {shownRows.map((r) => (
                              <tr key={r.line} className={r.errors.length ? 'bg-jit-red/5 align-top' : 'align-top'}>
                                <td className="px-3 py-1.5 text-[#737775]">{r.line}</td>
                                <td className="px-3 py-1.5 font-mono">{r.rollNumber || '—'}</td>
                                <td className="px-3 py-1.5">{r.name || '—'}</td>
                                <td className="px-3 py-1.5">{r.email || '—'}</td>
                                <td className="px-3 py-1.5">{r.department || '—'}</td>
                                <td className="px-3 py-1.5 whitespace-nowrap">
                                  {r.yearCode ? `${r.yearCode} · Sem ${r.semester ?? '?'} · Div ${r.division ?? '?'}` : '—'}
                                </td>
                                <td className="px-3 py-1.5 font-mono">{r.username || '—'}</td>
                                <td className="px-3 py-1.5">
                                  {r.errors.length === 0 ? (
                                    <span className="text-academic-green-dark font-semibold">Ready</span>
                                  ) : (
                                    <ul className="text-jit-red space-y-0.5 min-w-[200px]">
                                      {r.errors.map((m) => <li key={m}>{m}</li>)}
                                    </ul>
                                  )}
                                </td>
                              </tr>
                            ))}
                          </tbody>
                        </table>
                      </div>
                    </div>
                  )}
                </div>
              )}
            </>
          )}
        </div>

        {/* Footer */}
        <div className="p-4 border-t border-[#E2E2DE] flex items-center justify-end gap-2 text-xs shrink-0 bg-white">
          {result ? (
            <button onClick={close} className="px-4 py-2 rounded-lg border border-[#E2E2DE] text-[#454746] hover:bg-[#F7F7F4] font-semibold">
              Done
            </button>
          ) : (
            <>
              <button onClick={close} disabled={busy != null} className="px-4 py-2 rounded-lg border border-[#E2E2DE] text-[#454746] hover:bg-[#F7F7F4] disabled:opacity-50">
                Cancel
              </button>
              <button
                onClick={() => send(true)}
                disabled={!csv.trim() || busy != null}
                className="px-4 py-2 rounded-lg border border-[#1E1F20] text-[#1E1F20] font-semibold hover:bg-[#F7F7F4] disabled:opacity-50 flex items-center gap-1.5"
              >
                {busy === 'validate' && <Loader2 className="w-3.5 h-3.5 animate-spin" />} Validate
              </button>
              <button
                onClick={() => send(false)}
                disabled={!canImport}
                title={canImport ? undefined : 'Validate the file and fix every problem first'}
                className="px-4 py-2 rounded-lg bg-jit-red hover:bg-jit-red-hover text-white font-semibold shadow-xs disabled:opacity-50 disabled:cursor-not-allowed flex items-center gap-1.5"
              >
                {busy === 'import' && <Loader2 className="w-3.5 h-3.5 animate-spin" />}
                {preview && canImport ? `Import ${preview.validRows} students` : 'Import'}
              </button>
            </>
          )}
        </div>
      </div>
    </div>
  );
};

const Pill: React.FC<{ tone: 'good' | 'bad' | 'neutral'; label: string }> = ({ tone, label }) => (
  <span className={`px-2.5 py-1 rounded-full text-[11px] font-semibold ${
    tone === 'good' ? 'bg-academic-green-light text-academic-green-dark'
      : tone === 'bad' ? 'bg-jit-red-light text-jit-red'
      : 'bg-[#F4F4F2] text-[#454746]'
  }`}>{label}</span>
);
