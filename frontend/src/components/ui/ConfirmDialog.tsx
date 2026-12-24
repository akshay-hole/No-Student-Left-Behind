import React, { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import { AlertTriangle, HelpCircle } from 'lucide-react';

export interface ConfirmOptions {
  title: string;
  description?: React.ReactNode;
  confirmLabel?: string;
  cancelLabel?: string;
  /** 'danger' paints the confirm button red and focuses Cancel first. */
  tone?: 'default' | 'danger';
}

type ConfirmFn = (options: ConfirmOptions) => Promise<boolean>;

const ConfirmContext = createContext<ConfirmFn | null>(null);

interface PendingConfirm extends ConfirmOptions {
  resolve: (ok: boolean) => void;
}

/**
 * In-app replacement for window.confirm: same promise-style usage, but styled, animated,
 * keyboard friendly (Enter confirms, Escape cancels) and readable by screen readers.
 */
export const ConfirmProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [pending, setPending] = useState<PendingConfirm | null>(null);
  const returnFocus = useRef<HTMLElement | null>(null);

  const confirm = useCallback<ConfirmFn>((options) => {
    returnFocus.current = document.activeElement as HTMLElement | null;
    return new Promise<boolean>((resolve) => setPending({ ...options, resolve }));
  }, []);

  const settle = useCallback((ok: boolean) => {
    setPending((current) => {
      current?.resolve(ok);
      return null;
    });
    window.setTimeout(() => returnFocus.current?.focus?.(), 0);
  }, []);

  return (
    <ConfirmContext.Provider value={confirm}>
      {children}
      <AnimatePresence>
        {pending && <ConfirmPanel key="confirm" options={pending} onSettle={settle} />}
      </AnimatePresence>
    </ConfirmContext.Provider>
  );
};

const ConfirmPanel: React.FC<{ options: ConfirmOptions; onSettle: (ok: boolean) => void }> = ({ options, onSettle }) => {
  const danger = options.tone === 'danger';
  const cancelRef = useRef<HTMLButtonElement>(null);
  const confirmRef = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    (danger ? cancelRef : confirmRef).current?.focus();
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        e.preventDefault();
        e.stopPropagation();
        onSettle(false);
      } else if (e.key === 'Tab') {
        // Keep focus inside the dialog: it only has two buttons.
        e.preventDefault();
        const next = document.activeElement === cancelRef.current ? confirmRef.current : cancelRef.current;
        next?.focus();
      }
    };
    window.addEventListener('keydown', onKey, true);
    return () => window.removeEventListener('keydown', onKey, true);
  }, [danger, onSettle]);

  const Icon = danger ? AlertTriangle : HelpCircle;

  return (
    <motion.div
      data-nslb-layer
      className="fixed inset-0 z-[90] flex items-center justify-center p-4 bg-black/45 backdrop-blur-xs"
      initial={{ opacity: 0 }}
      animate={{ opacity: 1 }}
      exit={{ opacity: 0 }}
      transition={{ duration: 0.15 }}
      onMouseDown={(e) => {
        if (e.target === e.currentTarget) onSettle(false);
      }}
    >
      <motion.div
        role="alertdialog"
        aria-modal="true"
        aria-labelledby="nslb-confirm-title"
        aria-describedby={options.description ? 'nslb-confirm-desc' : undefined}
        className="w-full max-w-md bg-white rounded-2xl border border-[#E2E2DE] shadow-pop p-5"
        initial={{ opacity: 0, scale: 0.95, y: 8 }}
        animate={{ opacity: 1, scale: 1, y: 0 }}
        exit={{ opacity: 0, scale: 0.97, y: 4 }}
        transition={{ type: 'spring', stiffness: 420, damping: 32 }}
      >
        <div className="flex items-start gap-3.5">
          <div className={`p-2.5 rounded-xl shrink-0 ${danger ? 'bg-jit-red-light text-jit-red' : 'bg-[#F0F0EC] text-[#454746]'}`}>
            <Icon className="w-5 h-5" />
          </div>
          <div className="min-w-0 pt-0.5">
            <h3 id="nslb-confirm-title" className="text-sm font-bold text-[#1E1F20] font-heading">
              {options.title}
            </h3>
            {options.description && (
              <div id="nslb-confirm-desc" className="mt-1.5 text-xs text-[#454746] leading-relaxed">
                {options.description}
              </div>
            )}
          </div>
        </div>
        <div className="mt-5 flex justify-end gap-2">
          <button
            ref={cancelRef}
            type="button"
            onClick={() => onSettle(false)}
            className="px-3.5 py-2 rounded-lg text-xs font-semibold text-[#454746] bg-white border border-[#E2E2DE] hover:bg-[#F7F7F4] transition-colors cursor-pointer"
          >
            {options.cancelLabel ?? 'Cancel'}
          </button>
          <button
            ref={confirmRef}
            type="button"
            onClick={() => onSettle(true)}
            className={`px-3.5 py-2 rounded-lg text-xs font-semibold text-white transition-colors cursor-pointer ${
              danger ? 'bg-jit-red hover:bg-jit-red-hover' : 'bg-[#1E1F20] hover:bg-black'
            }`}
          >
            {options.confirmLabel ?? 'Confirm'}
          </button>
        </div>
      </motion.div>
    </motion.div>
  );
};

/** Ask the user to confirm; resolves true when they confirm. */
export function useConfirm(): ConfirmFn {
  const fn = useContext(ConfirmContext);
  if (!fn) throw new Error('useConfirm must be used inside ConfirmProvider');
  return fn;
}
