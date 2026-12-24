import React, { useEffect } from 'react';
import { useAnimate, useReducedMotion } from 'motion/react';

/**
 * Fades and lifts the page in whenever `transitionKey` changes, without remounting the page:
 * admin tabs share one page component, and remounting it would refetch its data.
 *
 * The transform is removed once the animation ends. A leftover transform would turn this
 * wrapper into the containing block for `position: fixed` modals inside the page.
 */
export const PageTransition: React.FC<{ transitionKey: string; children: React.ReactNode }> = ({ transitionKey, children }) => {
  const [scope, animate] = useAnimate<HTMLDivElement>();
  const reduce = useReducedMotion();

  useEffect(() => {
    const el = scope.current;
    if (!el) return;
    const controls = reduce
      ? animate(el, { opacity: [0.6, 1] }, { duration: 0.15 })
      : animate(el, { opacity: [0, 1], y: [10, 0] }, { duration: 0.32, ease: [0.16, 1, 0.3, 1] });
    controls.then(() => {
      el.style.transform = '';
    });
    return () => {
      controls.stop();
      el.style.transform = '';
      el.style.opacity = '';
    };
    // Replays only when the page changes.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [transitionKey]);

  return <div ref={scope}>{children}</div>;
};
