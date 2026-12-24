/**
 * Counts API requests in flight so the top progress bar can show that something is loading.
 * apiClient calls start/end from its interceptors; components read it with useApiActivity.
 */
import { useSyncExternalStore } from 'react';

type Listener = () => void;

let pending = 0;
const listeners = new Set<Listener>();

function emit() {
  listeners.forEach((l) => l());
}

export const apiActivity = {
  start() {
    pending += 1;
    emit();
  },
  end() {
    pending = Math.max(0, pending - 1);
    emit();
  },
  subscribe(listener: Listener) {
    listeners.add(listener);
    return () => {
      listeners.delete(listener);
    };
  },
  pending() {
    return pending;
  },
};

/** Number of API requests currently in flight. */
export function useApiActivity(): number {
  return useSyncExternalStore(apiActivity.subscribe, apiActivity.pending, apiActivity.pending);
}
