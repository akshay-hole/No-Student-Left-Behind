import { useEffect, useState } from 'react';
import { activeAssessments } from '../../services/academicUpdates';
import apiClient from '../../services/apiClient';

interface Component {
  id: number;
  componentCode: string;
  displayName: string;
  isActive: boolean;
  sequenceOrder: number;
  maxRawMarks: number;
  weightagePercent: number;
}
interface Scheme {
  components: Component[];
  remediationThresholdPercentage: number;
}

export function usePublishedAssessments(subjectId?: number | null) {
  const [result, setResult] = useState<{ subjectId: number; scheme?: Scheme; error?: string }>();
  const [choice, setChoice] = useState<{ subjectId: number; code: string }>();

  useEffect(() => {
    if (!subjectId) return;
    const controller = new AbortController();
    apiClient.get<Scheme>('/assessments/schemes/published', { params: { subjectId }, signal: controller.signal })
      .then(({ data }) => {
        if (!controller.signal.aborted) setResult({ subjectId, scheme: data });
      })
      .catch(error => {
        if (!controller.signal.aborted) setResult({ subjectId, error:
          [400, 404].includes(error.response?.status) ? 'No published scheme' : 'Could not load assessments' });
      });
    return () => controller.abort();
  }, [subjectId]);

  const current = result?.subjectId === subjectId ? result : undefined;
  const components = activeAssessments(current?.scheme?.components);
  const selected = components.find(item => choice?.subjectId === subjectId && item.componentCode === choice?.code)
    ?? components[0];
  const isLoadingScheme = Boolean(subjectId && !current);
  return {
    components, selected, isLoadingScheme,
    examType: selected?.componentCode ?? '',
    setExamType: (code: string) => { if (subjectId) setChoice({ subjectId, code }); },
    remediationThreshold: current?.scheme?.remediationThresholdPercentage,
    emptyMessage: isLoadingScheme ? 'Loading assessments...' : current?.error ?? 'No active assessments',
  };
}
