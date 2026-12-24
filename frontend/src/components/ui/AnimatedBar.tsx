import React from 'react';
import { motion } from 'motion/react';

/** The filled part of a progress bar; grows from empty to `percent` when it appears or changes. */
export const AnimatedBar: React.FC<{ percent: number | null | undefined; className?: string; delay?: number }> = ({
  percent,
  className = '',
  delay = 0.1,
}) => {
  const width = Math.max(0, Math.min(100, Number.isFinite(percent as number) ? (percent as number) : 0));
  return (
    <motion.div
      className={className}
      initial={{ width: '0%' }}
      animate={{ width: `${width}%` }}
      transition={{ duration: 0.9, delay, ease: [0.16, 1, 0.3, 1] }}
    />
  );
};
