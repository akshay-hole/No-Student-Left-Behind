import { useEffect, useState, type FormEvent } from 'react'
import { toast } from 'sonner'
import apiClient, { getApiErrorMessage } from '../../services/apiClient'

type Upload = { id: number; title: string; instructions?: string; questions: string[]; dueDate?: string; points: number }

export function UnpublishedAssignments({ subjectId, subjectName, onPublished }: { subjectId: number; subjectName: string; onPublished: (id: number) => void }) {
  const [uploads, setUploads] = useState<Upload[]>([])
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  useEffect(() => {
    const controller = new AbortController()
    apiClient.get<Upload[]>('/faculty/work/unpublished', { params: { subjectId }, signal: controller.signal })
      .then(res => { if (!controller.signal.aborted) setUploads(res.data) })
      .catch(err => { if (!controller.signal.aborted) setError(getApiErrorMessage(err, 'Could not check for earlier uploads.')) })
    return () => controller.abort()
  }, [subjectId])

  async function publish(e: FormEvent<HTMLFormElement>, upload: Upload) {
    e.preventDefault()
    const data = Object.fromEntries(new FormData(e.currentTarget))
    setBusy(true)
    setError('')
    try {
      const res = await apiClient.post<number>('/faculty/work/publish/' + upload.id, data)
      toast.success('Published to ' + res.data + ' students.')
      onPublished(upload.id)
    } catch (err) {
      setError(getApiErrorMessage(err, 'Unable to publish this assignment.'))
    } finally { setBusy(false) }
  }

  if (!uploads.length && !error) return null
  return <div className="rounded-xl border border-amber-200 bg-amber-50 p-4 text-sm">
    {error && <p role="alert" className="text-jit-red">{error}</p>}
    {uploads.length > 0 && <details>
      <summary className="cursor-pointer font-semibold">Earlier uploads without recipients ({uploads.length})</summary>
      <p className="mt-2 text-xs">Publishing sends the work to all active students in your currently allocated divisions for <strong>{subjectName}</strong>. Check the instructions and deadline first.</p>
      {uploads.map(item => <form key={item.id} onSubmit={e => publish(e, item)} className="mt-4 space-y-3 rounded-lg bg-white p-4">
        <h3 className="font-semibold">{item.title} · {item.points} pts</h3>
        <p className="whitespace-pre-wrap break-words">{item.instructions}</p>
        <ol className="list-decimal space-y-2 pl-5">{item.questions.map((q,i) => <li className="break-words" key={i}>{q}</li>)}</ol>
        <div className="flex flex-wrap items-end gap-3 text-xs">
          <label>Due date<input required name="dueDate" type="date" defaultValue={item.dueDate ?? ''} className="mt-1 block rounded-lg border p-2" /></label>
          <label>Submission method<select name="mode" className="mt-1 block rounded-lg border p-2">
            <option value="PHYSICAL">Physical hand-in</option><option value="FILE">PDF or photo</option><option value="LINK">HTTPS link</option>
          </select></label>
          <button disabled={busy} className="rounded-lg bg-jit-red px-4 py-2 font-bold text-white disabled:opacity-50">Publish to current roster</button>
        </div>
      </form>)}
    </details>}
  </div>
}
