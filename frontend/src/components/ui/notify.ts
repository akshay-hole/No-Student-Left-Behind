import { toast } from 'sonner';

const FAILURE = /\b(fail(ed|s|ure)?|error|could ?n[o']t|cannot|unable|denied|invalid|not allowed|rejected|refused)\b/i;

/**
 * Show a short message in the shared toast stack. Messages that report a failure are shown as
 * errors (red); everything else as success (green). Use notify.error / notify.success to force one.
 */
export function notify(message: string): void {
  if (FAILURE.test(message)) toast.error(message);
  else toast.success(message);
}

notify.success = (message: string, description?: string) => {
  toast.success(message, description ? { description } : undefined);
};

notify.error = (message: string, description?: string) => {
  toast.error(message, description ? { description } : undefined);
};

notify.info = (message: string, description?: string) => {
  toast.info(message, description ? { description } : undefined);
};
