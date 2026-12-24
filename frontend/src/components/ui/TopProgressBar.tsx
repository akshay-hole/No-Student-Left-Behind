import React, { useEffect, useState } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import { useApiActivity } from './apiActivity';

type Phase = 'idle' | 'loading' | 'done';

/** Delay before the bar appears, so quick requests do not flash it. */
const SHOW_AFTER_MS = 150;

/**
 * A thin bar across the top of the window while the app is talking to the server, like the
 * one browsers and GitHub show. It creeps towards the end while waiting and completes when
 * the last request finishes.
 */
export const TopProgressBar: React.FC = () => {
  const pending = useApiActivity();
  const [phase, setPhase] = useState<Phase>('idle');

  useEffect(() => {
    if (pending > 0) {
      if (phase === 'loading') return;
      const t = window.setTimeout(() => setPhase('loading'), phase === 'done' ? 0 : SHOW_AFTER_MS);
      return () => window.clearTimeout(t);
    }
    if (phase === 'loading') {
      setPhase('done');
      return;
    }
    if (phase === 'done') {
      const t = window.setTimeout(() => setPhase('idle'), 350);
      return () => window.clearTimeout(t);
    }
  }, [pending, phase]);

  return (
    <AnimatePresence>
      {phase !== 'idle' && (
        <motion.div
          key="top-progress"
          role="progressbar"
          aria-label="Loading"
          aria-busy={phase === 'loading'}
          className="fixed top-0 left-0 z-[100] h-[3px] rounded-r-full bg-jit-red shadow-[0_0_8px_rgba(165,30,23,0.55)] pointer-events-none"
          initial={{ width: '0%', opacity: 1 }}
          animate={phase === 'loading' ? { width: '85%', opacity: 1 } : { width: '100%', opacity: 1 }}
          exit={{ opacity: 0, transition: { duration: 0.25 } }}
          transition={phase === 'loading' ? { duration: 6, ease: [0.1, 0.7, 0.3, 1] } : { duration: 0.2, ease: 'easeOut' }}
        />
      )}
    </AnimatePresence>
  );
};
