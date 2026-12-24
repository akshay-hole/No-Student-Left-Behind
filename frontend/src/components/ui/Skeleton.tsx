import React from 'react';

/** A shimmering placeholder block. Size it with Tailwind classes (h-4 w-32 ...). */
export const Skeleton: React.FC<{ className?: string }> = ({ className = '' }) => (
  <div className={`skeleton ${className}`} aria-hidden="true" />
);

/**
 * Placeholder for a list or table that is loading: rows shaped like the content to come,
 * instead of a lone spinner. `label` is read out by screen readers.
 */
export const SkeletonList: React.FC<{ rows?: number; label?: string; className?: string }> = ({
  rows = 4,
  label = 'Loading',
  className = '',
}) => (
  <div role="status" aria-live="polite" className={`bg-white border border-[#E2E2DE] rounded-xl p-4 space-y-3.5 ${className}`}>
    <span className="sr-only">{label}…</span>
    {Array.from({ length: rows }, (_, i) => (
      <div key={i} className="flex items-center gap-3">
        <Skeleton className="w-9 h-9 rounded-lg shrink-0" />
        <div className="flex-1 space-y-2">
          <Skeleton className="h-3" />
          <Skeleton className={`h-2.5 ${i % 2 === 0 ? 'w-2/3' : 'w-1/2'}`} />
        </div>
        <Skeleton className="hidden sm:block h-6 w-16 rounded-full" />
      </div>
    ))}
  </div>
);
