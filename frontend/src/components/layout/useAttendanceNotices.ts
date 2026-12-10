import { useCallback, useEffect, useState } from 'react';
import apiClient from '../../services/apiClient';
import type { UserRole } from '../../context/AuthContext';
import type { NavTab } from './Sidebar';

export type NoticeTone = 'critical' | 'warning' | 'info' | 'good';

export interface Notice {
  key: string;
  title: string;
  text: string;
  tone: NoticeTone;
  tab: NavTab;
  /** Sub-view of the attendance screen to open, for staff. */
  view?: 'alerts' | 'corrections';
}

interface StudentAlert { level: string; code: string; text: string; subjectCode: string; subjectName: string }
interface StudentCorrection { id: number; status: string; subjectCode: string; sessionDate: string; reviewedAt: string | null; reviewerNote: string | null }
interface StaffAlerts { studentsFlagged: number; thresholdPercentage: number; counts: Record<string, number> }

const RECENT_REVIEW_DAYS = 7;

const toneFor = (level: string): NoticeTone =>
  level === 'CRITICAL' ? 'critical' : level === 'WARNING' ? 'warning' : 'info';

/**
 * Real attendance notices for the top bar: the student's own per-subject alerts and reviewed
 * correction requests, or - for staff - pending correction requests and flagged students.
 * Nothing is shown when nothing is known; no placeholder notices.
 */
export function useAttendanceNotices(role: UserRole | undefined) {
  const [notices, setNotices] = useState<Notice[]>([]);
  const [loaded, setLoaded] = useState(false);

  const refresh = useCallback(async () => {
    if (!role) return;
    try {
      if (role === 'STUDENT') {
        const res = await apiClient.get<{ alerts?: StudentAlert[]; corrections?: StudentCorrection[] }>('/attendance/me');
        const alerts = res.data.alerts ?? [];
        const since = Date.now() - RECENT_REVIEW_DAYS * 86_400_000;
        const reviewed = (res.data.corrections ?? []).filter(
          (c) => c.status !== 'PENDING' && c.reviewedAt && new Date(c.reviewedAt).getTime() >= since
        );
        setNotices([
          ...alerts.map((a, i): Notice => ({
            key: `alert-${a.subjectCode}-${a.code}-${i}`,
            title: `${a.subjectCode} · ${a.subjectName}`,
            text: a.text,
            tone: toneFor(a.level),
            tab: 'attendance',
          })),
          ...reviewed.map((c): Notice => ({
            key: `correction-${c.id}`,
            title: `Correction ${c.status === 'APPROVED' ? 'approved' : 'rejected'} · ${c.subjectCode}`,
            text: c.status === 'APPROVED'
              ? `Your absence on ${c.sessionDate} is now marked present.`
              : `Your request for ${c.sessionDate} was rejected${c.reviewerNote ? `: ${c.reviewerNote}` : '.'}`,
            tone: c.status === 'APPROVED' ? 'good' : 'warning',
            tab: 'attendance',
          })),
        ]);
      } else {
        const tab: NavTab = role === 'FACULTY' ? 'faculty-attendance' : 'admin-attendance';
        const [corrections, alerts] = await Promise.all([
          apiClient.get<unknown[]>('/attendance/corrections').then((r) => r.data).catch(() => null),
          apiClient.get<StaffAlerts>('/attendance/alerts').then((r) => r.data).catch(() => null),
        ]);
        const next: Notice[] = [];
        if (corrections && corrections.length > 0) {
          next.push({
            key: 'corrections',
            title: `${corrections.length} attendance correction request${corrections.length === 1 ? '' : 's'}`,
            text: 'Students asked for an absence to be reviewed.',
            tone: 'warning',
            tab,
            view: 'corrections',
          });
        }
        if (alerts && alerts.studentsFlagged > 0) {
          const c = alerts.counts || {};
          const parts = [
            c.CRITICAL ? `${c.CRITICAL} critical` : null,
            c.WARNING ? `${c.WARNING} below ${alerts.thresholdPercentage}% or absent repeatedly` : null,
            c.WATCH ? `${c.WATCH} at the limit` : null,
          ].filter(Boolean);
          next.push({
            key: 'alerts',
            title: `${alerts.studentsFlagged} student${alerts.studentsFlagged === 1 ? '' : 's'} flagged for attendance`,
            text: parts.length ? `Subject entries: ${parts.join(' · ')}.` : 'Open the alerts list for details.',
            tone: c.CRITICAL ? 'critical' : 'warning',
            tab,
            view: 'alerts',
          });
        }
        setNotices(next);
      }
    } catch {
      setNotices([]);
    } finally {
      setLoaded(true);
    }
  }, [role]);

  useEffect(() => { refresh(); }, [refresh]);

  return { notices, loaded, refresh };
}
