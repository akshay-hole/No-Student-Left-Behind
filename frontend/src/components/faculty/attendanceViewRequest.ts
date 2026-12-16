export type AttendanceView = 'take' | 'summary' | 'alerts' | 'corrections';

const KEY = 'nslb.attendance.requestedView';
export const ATTENDANCE_VIEW_EVENT = 'nslb:attendance-view';

const VIEWS: AttendanceView[] = ['take', 'summary', 'alerts', 'corrections'];

/**
 * Asks the staff attendance screen to open a particular sub-view (e.g. from a top-bar notice).
 * Works whether or not the screen is mounted yet: a mounted screen gets the event, a screen
 * mounted afterwards picks the request up from session storage.
 */
export function requestAttendanceView(view: AttendanceView) {
  try { sessionStorage.setItem(KEY, view); } catch { /* storage unavailable */ }
  window.dispatchEvent(new CustomEvent<AttendanceView>(ATTENDANCE_VIEW_EVENT, { detail: view }));
}

/** Reads and clears a pending request. */
export function takeRequestedAttendanceView(): AttendanceView | null {
  try {
    const v = sessionStorage.getItem(KEY);
    sessionStorage.removeItem(KEY);
    return VIEWS.includes(v as AttendanceView) ? (v as AttendanceView) : null;
  } catch {
    return null;
  }
}
