import { useEffect, useRef, useState, type FormEvent } from 'react';
import { Plus, RefreshCw, UserRoundCheck, X } from 'lucide-react';
import { toast } from 'sonner';
import apiClient, { getApiErrorMessage } from '../../services/apiClient';
import { classOverlaps, workload, type Board, type Allocation } from '../../services/allocations';

const path = '/admin/allocations';
const field = 'rounded-lg border border-[#DADBD7] bg-white px-3 py-2.5 text-sm font-normal min-w-0 disabled:bg-[#F6F6F4]';
const button = 'rounded-lg border border-[#DADBD7] bg-white px-3 py-2 text-xs font-semibold hover:bg-[#F6F6F4] disabled:opacity-50';
const primary = 'rounded-lg bg-jit-red text-white px-4 py-2.5 text-xs font-bold hover:bg-jit-red-hover disabled:opacity-50';
const label = 'grid gap-1.5 text-xs font-semibold min-w-0';
const unique = (items: string[]) => [...new Set(items)].sort();
const divisionName = (code: string) => code === 'ALL' ? 'All divisions' : 'Division ' + code;
type Action = { mode: 'Assign' | 'Edit' | 'Reassign' | 'Remove'; row?: Allocation; teacher?: string };

function Editor({ board, action, initialYear, close }: {
  board: Board; action: Action; initialYear: string; close: (saved: boolean) => void;
}) {
  const dialog = useRef<HTMLDialogElement>(null);
  const { mode, row } = action;
  const original = board.courses.find(c => c.id === row?.subjectId);
  const courses = board.courses.filter(c => c.available || c.id === row?.subjectId);
  const departments = unique(courses.map(c => c.department));
  const [department, setDepartment] = useState(original?.department ?? (departments.length === 1 ? departments[0] : ''));
  const [stage, setStage] = useState(original?.stage ?? '');
  const [semester, setSemester] = useState(original?.semester ?? 0);
  const [subjectId, setSubject] = useState(row?.subjectId ?? 0);
  const [session, setSession] = useState(row?.academicYear || initialYear || board.years[0] || '');
  const [start, setStart] = useState('');
  const [division, setDivision] = useState(row?.division ?? '');
  const [custom, setCustom] = useState('');
  const [username, setUsername] = useState(mode === 'Reassign' ? '' : row?.facultyUsername ?? action.teacher ?? '');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const year = session || (/^[1-9]\d{3}$/.test(start) && +start < 9999 ? 'AY ' + start + '-' + (+start + 1) : '');
  const section = division === '+' ? custom.trim().toUpperCase().replace(/^DIV(ISION)?\.?\s*/, '') : division;
  const byDept = courses.filter(c => c.department === department);
  const byStage = byDept.filter(c => c.stage === stage);
  const course = byStage.find(c => c.id === subjectId);
  const matches = section ? classOverlaps(board.rows, subjectId, year, section, row?.id) : [];
  const duplicate = matches.some(r => r.facultyUsername === username);
  const teacher = board.teachers.find(t => t.username === username);
  const load = workload(board.rows, username, year);
  const removing = mode === 'Remove';
  const reassigning = mode === 'Reassign';
  const valid = course?.available && teacher && year && section && !(division === '+' && section === 'ALL') && !duplicate && (!reassigning || username !== row?.facultyUsername);
  const clearSubject = () => { setSubject(0); setDivision(''); setCustom(''); };
  useEffect(() => {
    const el = dialog.current!;
    el.showModal();
    return () => el.close();
  }, []);

  async function submit(e: FormEvent) {
    e.preventDefault();
    if (busy || (!removing && !valid)) return;
    setBusy(true);
    setError('');
    const data = { subjectId, facultyUsername: username, academicYear: year, division: section };
    try {
      if (removing) await apiClient.delete(path + '/' + row!.id);
      else if (row) await apiClient.put(path + '/' + row.id, data);
      else await apiClient.post(path, data);
      toast.success(removing ? 'Allocation removed.' : 'Allocation saved.');
      close(true);
    } catch (err) {
      setError(getApiErrorMessage(err, 'Could not save this change.'));
      setBusy(false);
    }
  }

  return <dialog ref={dialog} aria-labelledby="allocation-title" onCancel={e => { e.preventDefault(); if (!busy) close(false); }}
    className="m-auto w-[min(94vw,660px)] rounded-2xl bg-white text-[#202320] backdrop:bg-black/40 shadow-2xl">
    <form onSubmit={submit} className="p-5 sm:p-7 space-y-5">
      <div className="flex items-center justify-between gap-3">
        <h2 id="allocation-title" className="text-lg font-bold">{{Assign: 'Assign subject', Edit: 'Edit allocation', Reassign: 'Reassign subject', Remove: 'Remove allocation?'}[mode]}</h2>
        <button type="button" disabled={busy} aria-label="Close" onClick={() => close(false)}><X size={19} /></button>
      </div>
      {row && <div className="rounded-xl bg-[#F5F6F3] p-4 text-sm">
        <strong>{original?.code} · {original?.name}</strong>
        <p>{row.facultyName} · {divisionName(row.division)} · {row.academicYear}</p>
      </div>}
      {removing ? <p className="text-sm">This removes the teaching allocation immediately. Recorded marks and attendance will be kept. Access through any other active allocations will remain.</p> : <>
        {!reassigning && <div className="grid gap-4 sm:grid-cols-2">
          <label className={label}>Academic year
            <select className={field} value={session} onChange={e => setSession(e.target.value)}>
              {row && !board.years.includes(row.academicYear) && <option>{row.academicYear}</option>}
              {board.years.map(y => <option key={y}>{y}</option>)}<option value="">Enter a new year</option>
            </select>
          </label>
          {!session && <label className={label}>Starting year {year && '· ' + year}
            <input className={field} type="number" value={start} onChange={e => setStart(e.target.value)} required min={1000} max={9998} />
          </label>}
          <label className={label}>Department
            <select className={field} required value={department} onChange={e => { setDepartment(e.target.value); setStage(''); setSemester(0); clearSubject(); }}>
              <option value="">Choose department</option>{departments.map(d => <option key={d}>{d}</option>)}
            </select>
          </label>
          <label className={label}>Year of study
            <select className={field} required disabled={!department} value={stage} onChange={e => { setStage(e.target.value); setSemester(0); clearSubject(); }}>
              <option value="">Choose year</option>{unique(byDept.map(c => c.stage)).map(s => <option key={s}>{s}</option>)}
            </select>
          </label>
          <label className={label}>Semester
            <select className={field} disabled={!stage} value={semester} onChange={e => { setSemester(+e.target.value); clearSubject(); }}>
              <option value={0}>Choose semester</option>{[...new Set(byStage.map(c => c.semester))].sort((a,b) => a-b).map(s => <option key={s}>{s}</option>)}
            </select>
          </label>
          <label className={label + ' sm:col-span-2'}>Subject
            <select className={field} disabled={!semester} value={subjectId} onChange={e => { clearSubject(); setSubject(+e.target.value); }}>
              <option value={0}>Choose subject</option>
              {byStage.filter(c => c.semester === semester).map(c => <option key={c.id} disabled={!c.available} value={c.id}>{c.code} · {c.name}</option>)}
            </select>
          </label>
          <label className={label}>Division
            <select className={field} required disabled={!subjectId} value={division} onChange={e => setDivision(e.target.value)}>
              <option value="">Choose division</option>
              {course?.divisions.filter(d => d !== 'ALL').map(d => <option key={d}>{d}</option>)}
              <option value="ALL">All divisions</option><option value="+">Enter a new division</option>
            </select>
          </label>
          {division === '+' && <label className={label}>Division code
            <input className={field} required value={custom} maxLength={20} onChange={e => setCustom(e.target.value)} />
          </label>}
        </div>}
        <label className={label}>{reassigning ? 'New faculty member' : 'Faculty member'}
          <select className={field} value={teacher ? username : ''} required onChange={e => setUsername(e.target.value)}>
            <option value="">Choose faculty</option>
            {board.teachers.map(t => <option key={t.username} value={t.username} disabled={reassigning && row?.facultyUsername === t.username}>
              {t.name} · {t.employeeCode} · {t.department}
            </option>)}
          </select>
        </label>
        {teacher && year && <p className="text-xs text-[#575D58]">Current workload in {year} · {load.classes} allocations across {load.subjects} subjects</p>}
        {division === '+' && section === 'ALL' && <p role="alert" className="text-sm text-jit-red">Choose All divisions from the menu to grant access across the subject.</p>}
        {duplicate ? <p role="alert" className="text-sm text-jit-red">This faculty member already covers this division for the selected subject and year.</p>
          : matches.length > 0 && <p className="text-xs text-amber-800">Also assigned to {matches.map(r => r.facultyName).join(', ')}. Saving keeps those allocations active.</p>}
        <p className="text-xs text-[#575D58]">Access starts immediately and continues until removal, regardless of the academic year label.</p>
      </>}
      {error && <p role="alert" className="text-sm text-jit-red">{error}</p>}
      <div className="flex justify-end gap-2">
        <button type="button" className={button} disabled={busy} onClick={() => close(false)}>Cancel</button>
        <button className={primary} disabled={busy || (!removing && !valid)}>{busy ? 'Saving…' : mode === 'Edit' ? 'Save changes' : mode}</button>
      </div>
    </form>
  </dialog>;
}

export default function FacultyAllocations() {
  const [board, setBoard] = useState<Board>();
  const [action, setAction] = useState<Action>();
  const [error, setError] = useState('');
  const [revision, setRevision] = useState(0);
  const [query, setQuery] = useState('');
  const [year, setYear] = useState('');
  const [department, setDepartment] = useState('');
  const [showLoad, setShowLoad] = useState(false);
  const refresh = () => { setBoard(undefined); setError(''); setRevision(r => r + 1); };
  useEffect(() => {
    const ctrl = new AbortController();
    apiClient.get<Board>(path, { signal: ctrl.signal }).then(res => {
      if (!ctrl.signal.aborted) setBoard(res.data);
    }).catch(err => { if (!ctrl.signal.aborted) setError(getApiErrorMessage(err, 'Could not load allocations.')); });
    return () => ctrl.abort();
  }, [revision]);
  if (!board) return error ? <div role="alert">{error} <button className={button} onClick={refresh}>Retry</button></div>
    : <p role="status">Loading allocations…</p>;

  const { courses, teachers, rows, years } = board;
  const byId = new Map(courses.map(c => [c.id, c]));
  const filtered = rows.filter(r => (!year || r.academicYear === year) && (!department || byId.get(r.subjectId)?.department === department));
  const search = query.toLowerCase().trim();
  const visible = filtered.filter(r => {
    const c = byId.get(r.subjectId)!;
    return [c.name, c.code, c.department, c.stage, r.facultyName, r.facultyUsername, divisionName(r.division)].join(' ').toLowerCase().includes(search);
  });
  // Include visiting instructors in the workload view even when their home department is outside the catalog.
  const people = new Map(teachers.map(t => [t.username, t]));
  for (const r of filtered) {
    if (!people.has(r.facultyUsername)) people.set(r.facultyUsername, {
      username: r.facultyUsername, name: r.facultyName, department: '', employeeCode: '',
    });
  }
  const loads = [...people.values()].map(t => ({ ...t, ...workload(filtered, t.username, year) }))
    .filter(t => (!department || t.classes || t.department === department) &&
      [t.name, t.username, t.employeeCode, t.department].join(' ').toLowerCase().includes(search))
    .sort((a, b) => b.classes - a.classes || a.name.localeCompare(b.name));
  const ready = courses.some(c => c.available) && teachers.length > 0;
  const noResults = <p className="text-sm p-8 text-center text-[#656965]">{query || year || department ? 'No matches. Try changing the filters.' : 'No active allocations yet.'}</p>;
  return <section className="space-y-4 text-[#1E1F20]">
    <div className="rounded-2xl border border-[#E2E2DE] bg-white p-5">
      <div className="flex flex-wrap justify-between items-center gap-4">
        <div><h1 className="flex items-center gap-2 font-bold text-xl"><UserRoundCheck size={21} className="text-jit-red" />Faculty Subject Allocation</h1>
          <p className="mt-1 text-xs text-[#656965]">Manage teaching access and compare assignments by academic year.</p></div>
        <div className="flex gap-2">
          <button className={button} onClick={refresh} aria-label="Refresh allocations"><RefreshCw size={15} /></button>
          <button className={primary + ' flex gap-2 items-center'} disabled={!ready} onClick={() => setAction({ mode: 'Assign' })}><Plus size={16} />Assign subject</button>
        </div>
      </div>
      {!ready && <p className="mt-3 text-sm text-amber-800">Add an active faculty member and publish a subject in your department to enable assignment.</p>}
      <div className="flex flex-wrap gap-3 mt-5">
        <select aria-label="Filter academic year" className={field} value={year} onChange={e => setYear(e.target.value)}>
          <option value="">All academic years</option>{years.map(y => <option key={y}>{y}</option>)}
        </select>
        <select aria-label="Filter subject department" className={field + ' max-w-full'} value={department} onChange={e => setDepartment(e.target.value)}>
          <option value="">All subject departments</option>{unique(courses.map(c => c.department)).map(d => <option key={d}>{d}</option>)}
        </select>
        <input type="search" aria-label="Search allocations" placeholder={showLoad ? 'Search faculty or employee code' : 'Search faculty, subject or division'}
          value={query} onChange={e => setQuery(e.target.value)} className={field + ' flex-1 min-w-52'} />
      </div>
    </div>
    <div className="rounded-2xl border border-[#E2E2DE] bg-white overflow-hidden">
      <div className="flex flex-wrap gap-2 items-center p-4">
        {[false,true].map(load => <button key={String(load)} aria-pressed={showLoad === load} onClick={() => { setShowLoad(load); setQuery(''); }}
          className="rounded-lg px-3 py-2 text-xs font-semibold aria-pressed:bg-[#202522] aria-pressed:text-white hover:bg-[#F4F4F1]">
          {load ? 'Faculty workload' : 'Active allocations'}{showLoad === load && ' · ' + (load ? loads.length : visible.length)}
        </button>)}
      </div>
      {showLoad && <p className="px-5 pb-4 text-xs text-[#656965]">Counts cover the selected subject departments and years. An all-divisions allocation counts once. Hours are not tracked.</p>}
      <div className="overflow-x-auto">
        {showLoad ? !loads.length ? noResults : <table className="w-full text-left text-sm">
          <thead className="bg-[#F6F7F4] text-xs text-[#656965]"><tr>{['Faculty','Subjects','Allocations','Actions'].map(h => <th key={h} className="px-5 py-3">{h}</th>)}</tr></thead>
          <tbody>{loads.map(t => <tr key={t.username} className="border-t border-[#EEE]">
            <td className="px-5 py-4 font-semibold">{t.name}<p className="text-xs text-[#656965] font-normal">{t.employeeCode || t.username} {t.department}</p></td>
            <td className="px-5">{t.subjects}</td><td className="px-5 font-bold">{t.classes}</td>
            <td className="px-5">{t.employeeCode && <button disabled={!ready} className={button} onClick={() => setAction({ mode: 'Assign', teacher: t.username })}>Assign</button>}</td>
          </tr>)}</tbody>
        </table> : !visible.length ? noResults : <table className="w-full text-left text-sm">
          <thead className="bg-[#F6F7F4] text-xs text-[#656965]"><tr>{['Subject','Class','Faculty','Actions'].map(h => <th key={h} className="px-5 py-3">{h}</th>)}</tr></thead>
          <tbody>{visible.map(r => {
            const c = byId.get(r.subjectId)!;
            return <tr key={r.id} className="border-t border-[#EEE]">
              <td className="px-5 py-4 min-w-48"><strong>{c.code} · {c.name}</strong><p className="text-xs text-[#656965]">{c.department}{!c.available && ' · Unpublished'}</p></td>
              <td className="px-5 py-3 whitespace-nowrap">{c.stage} · Sem {c.semester} · {divisionName(r.division)}<p className="text-xs text-[#656965]">{r.academicYear}</p></td>
              <td className="px-5 py-3">{r.facultyName}<p className="text-xs text-[#656965]">{r.facultyUsername}</p></td>
              <td className="px-5 py-3"><div className="flex gap-3 text-xs font-semibold">
                {(['Edit','Reassign','Remove'] as const).map(mode => <button key={mode} className="hover:underline last:text-jit-red disabled:opacity-40"
                  disabled={mode === 'Reassign' && !c.available} onClick={() => setAction({ mode, row: r })}>{mode}</button>)}
              </div></td>
            </tr>;
          })}</tbody>
        </table>}
      </div>
    </div>
    {action && <Editor board={board} action={action} initialYear={year} close={saved => {
      setAction(undefined);
      if (saved) refresh();
    }} />}
  </section>;
}
