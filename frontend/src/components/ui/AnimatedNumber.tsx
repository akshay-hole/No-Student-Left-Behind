import React, { useEffect, useLayoutEffect, useRef } from 'react';
import { animate, useReducedMotion } from 'motion/react';

interface AnimatedNumberProps {
  value: number;
  /** Digits after the decimal point. Defaults to the precision of `value` (max 2). */
  decimals?: number;
  suffix?: string;
  duration?: number;
  className?: string;
}

function precisionOf(n: number): number {
  if (Number.isInteger(n)) return 0;
  const digits = (String(n).split('.')[1] || '').length;
  return Math.min(2, digits);
}

function formatNumber(n: number, places: number, suffix: string): string {
  return n.toLocaleString(undefined, { minimumFractionDigits: places, maximumFractionDigits: places }) + suffix;
}

/**
 * Counts up to `value` when it first appears and glides to new values when it changes.
 * The text is written straight to the DOM on each frame (no React re-render per frame), so the
 * span deliberately has no React children.
 */
export const AnimatedNumber: React.FC<AnimatedNumberProps> = ({ value, decimals, suffix = '', duration = 0.9, className }) => {
  const ref = useRef<HTMLSpanElement>(null);
  const shown = useRef(0);
  const reduce = useReducedMotion();
  const places = decimals ?? precisionOf(value);

  // Paint the starting value before the browser shows the span.
  useLayoutEffect(() => {
    if (ref.current) ref.current.textContent = formatNumber(reduce ? value : shown.current, places, suffix);
    // Only on mount: later values are handled by the animation below.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    const node = ref.current;
    if (!node) return;
    if (reduce || !Number.isFinite(value)) {
      shown.current = value;
      node.textContent = formatNumber(value, places, suffix);
      return;
    }
    const controls = animate(shown.current, value, {
      duration,
      ease: [0.16, 1, 0.3, 1],
      onUpdate: (v) => {
        shown.current = v;
        node.textContent = formatNumber(v, places, suffix);
      },
      onComplete: () => {
        shown.current = value;
        node.textContent = formatNumber(value, places, suffix);
      },
    });
    return () => controls.stop();
  }, [value, places, suffix, duration, reduce]);

  return <span ref={ref} className={`tabular-nums ${className ?? ''}`} />;
};
