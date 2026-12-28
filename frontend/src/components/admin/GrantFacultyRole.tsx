import { useEffect, useRef, useState, type FormEvent } from 'react';
import apiClient, { getApiErrorMessage } from '../../services/apiClient';
import type { AdminUserRecord } from '../../services/mockAdminData';
import type { DepartmentRecord } from './CreateDepartmentModal';

const input = 'mt-1 block w-full rounded-lg border border-[#DADBD7] bg-white px-3 py-2 text-sm font-normal';

export default function GrantFacultyRole({ users, departments, close }: {
  users: AdminUserRecord[]; departments: DepartmentRecord[]; close: (saved: boolean) => void;
}) {
  const ref = useRef<HTMLDialogElement>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const candidates = users.filter(u => u.role === 'Dept Admin' && u.status === 'Active' && !u.roles?.includes('ROLE_FACULTY'));
  useEffect(() => {
    const dialog = ref.current!;
    dialog.showModal();
    return () => dialog.close();
  }, []);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const data = new FormData(event.currentTarget);
    setBusy(true);
    setError('');
    try {
      await apiClient.post('/admin/users/' + data.get('account') + '/faculty-role', {
        departmentId: Number(data.get('department')),
        employeeCode: data.get('employeeCode'),
        designation: data.get('designation'),
      });
      close(true);
    } catch (err) {
      setError(getApiErrorMessage(err, 'Unable to add the faculty role.'));
      setBusy(false);
    }
  }

  return <dialog ref={ref} aria-labelledby="faculty-grant-title" className="m-auto w-[min(94vw,500px)] rounded-2xl shadow-xl backdrop:bg-black/40"
    onCancel={e => { e.preventDefault(); if (!busy) close(false); }}>
    <form onSubmit={submit} className="p-6 space-y-4 text-xs text-[#202320] font-semibold">
      <h2 id="faculty-grant-title" className="text-lg font-bold">Add faculty role</h2>
      <p className="font-normal leading-relaxed">Keep the same login and department admin access. After saving, use Faculty Subject Allocation to assign teaching duties.</p>
      {candidates.length === 0 ? <p>No active department administrators are waiting for a faculty role.</p> : <>
        <label className="block">Department administrator
          <select name="account" className={input} required defaultValue="">
            <option value="">Select an existing account</option>
            {candidates.map(u => <option key={u.id} value={u.id}>{u.name} · {u.email}</option>)}
          </select>
        </label>
        <label className="block">Teaching department
          <select name="department" className={input} required defaultValue="">
            <option value="">Choose a department</option>
            {departments.filter(d => d.isActive).map(d => <option key={d.id} value={d.id}>{d.name}</option>)}
          </select>
        </label>
        <label className="block">Employee code<input className={input} required name="employeeCode" maxLength={50} /></label>
        <label className="block">Designation<input className={input} required name="designation" maxLength={100} /></label>
      </>}
      {error && <p role="alert" className="text-jit-red">{error}</p>}
      <div className="flex justify-end gap-3">
        <button type="button" disabled={busy} onClick={() => close(false)} className="rounded-lg border border-[#DDD] px-4 py-2">Cancel</button>
        <button disabled={busy || !candidates.length} className="rounded-lg bg-jit-red px-4 py-2 text-white disabled:opacity-50">
          {busy ? 'Saving…' : 'Add faculty role'}
        </button>
      </div>
    </form>
  </dialog>;
}
