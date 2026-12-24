import React, { useEffect, useRef } from 'react';
import { Command } from 'cmdk';
import { AnimatePresence, motion } from 'motion/react';
import { ArrowRight, CornerDownLeft, KeyRound, LogOut, Search } from 'lucide-react';
import type { UserRole } from '../../context/AuthContext';
import { navItemsFor, PALETTE_SHORTCUT, type NavTab } from './navItems';

interface CommandPaletteProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  role: UserRole | undefined;
  currentTab?: NavTab;
  onNavigate: (tab: NavTab) => void;
  onChangePassword: () => void;
  onSignOut: () => void;
}

/**
 * Quick jump (Ctrl+K / ⌘K): type a few letters of any page or action and press Enter.
 * Matches page names, descriptions and keywords ("marks" finds the grade sheet).
 */
export const CommandPalette: React.FC<CommandPaletteProps> = ({
  open,
  onOpenChange,
  role,
  currentTab,
  onNavigate,
  onChangePassword,
  onSignOut,
}) => {
  const returnFocus = useRef<HTMLElement | null>(null);
  const items = navItemsFor(role);

  // Global shortcut
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if ((e.ctrlKey || e.metaKey) && !e.altKey && e.key.toLowerCase() === 'k') {
        e.preventDefault();
        onOpenChange(!open);
      }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [open, onOpenChange]);

  // While open: Escape closes, Tab stays inside, focus returns to where it was afterwards.
  useEffect(() => {
    if (!open) return;
    returnFocus.current = document.activeElement as HTMLElement | null;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        e.preventDefault();
        e.stopPropagation();
        onOpenChange(false);
      } else if (e.key === 'Tab') {
        e.preventDefault();
      }
    };
    window.addEventListener('keydown', onKey, true);
    return () => {
      window.removeEventListener('keydown', onKey, true);
      const el = returnFocus.current;
      window.setTimeout(() => el?.focus?.(), 0);
    };
  }, [open, onOpenChange]);

  const run = (action: () => void) => {
    onOpenChange(false);
    // Let the palette start closing before the page changes underneath it.
    window.setTimeout(action, 60);
  };

  const itemClass =
    'group flex items-center gap-3 px-3 py-2.5 rounded-xl cursor-pointer select-none text-[#454746] ' +
    'data-[selected=true]:bg-[#F4F4F1] data-[selected=true]:text-[#1E1F20] transition-colors';

  return (
    <AnimatePresence>
      {open && (
        <motion.div
          key="palette"
          data-nslb-layer
          className="fixed inset-0 z-[80] bg-black/40 backdrop-blur-xs flex items-start justify-center p-4 pt-[12vh]"
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          exit={{ opacity: 0 }}
          transition={{ duration: 0.15 }}
          onMouseDown={(e) => {
            if (e.target === e.currentTarget) onOpenChange(false);
          }}
        >
          <motion.div
            role="dialog"
            aria-modal="true"
            aria-label="Quick jump"
            className="w-full max-w-xl bg-white rounded-2xl border border-[#E2E2DE] shadow-pop overflow-hidden"
            initial={{ opacity: 0, scale: 0.96, y: -8 }}
            animate={{ opacity: 1, scale: 1, y: 0 }}
            exit={{ opacity: 0, scale: 0.98, y: -4 }}
            transition={{ type: 'spring', stiffness: 460, damping: 34 }}
          >
            <Command label="Quick jump" loop>
              <div className="flex items-center gap-2.5 px-4 border-b border-[#ECECE8]">
                <Search className="w-4 h-4 text-[#737775] shrink-0" />
                <Command.Input
                  autoFocus
                  placeholder="Where do you want to go? Try “marks” or “attendance”"
                  className="w-full py-3.5 text-sm text-[#1E1F20] placeholder-[#9A9C9A] bg-transparent outline-none"
                />
                <kbd className="hidden sm:inline-flex text-[10px] font-semibold text-[#737775] bg-[#F4F4F1] border border-[#E2E2DE] rounded px-1.5 py-0.5">
                  Esc
                </kbd>
              </div>

              <Command.List className="max-h-[min(60vh,420px)] overflow-y-auto p-2 scroll-py-2">
                <Command.Empty className="py-10 text-center text-xs text-[#737775]">
                  Nothing matches. Try another word.
                </Command.Empty>

                <Command.Group
                  heading="Go to"
                  className="[&_[cmdk-group-heading]]:px-3 [&_[cmdk-group-heading]]:pt-1 [&_[cmdk-group-heading]]:pb-1.5 [&_[cmdk-group-heading]]:text-[10px] [&_[cmdk-group-heading]]:font-bold [&_[cmdk-group-heading]]:uppercase [&_[cmdk-group-heading]]:tracking-wider [&_[cmdk-group-heading]]:text-[#9A9C9A]"
                >
                  {items.map((item) => {
                    const Icon = item.icon;
                    const isCurrent = item.id === currentTab;
                    return (
                      <Command.Item
                        key={item.id}
                        value={item.label}
                        keywords={[item.hint, ...(item.keywords ?? [])]}
                        onSelect={() => run(() => onNavigate(item.id))}
                        className={itemClass}
                      >
                        <span className="w-8 h-8 rounded-lg bg-[#F7F7F4] border border-[#ECECE8] flex items-center justify-center shrink-0 group-data-[selected=true]:bg-jit-red-light group-data-[selected=true]:border-jit-red/20 group-data-[selected=true]:text-jit-red transition-colors">
                          <Icon className="w-4 h-4" />
                        </span>
                        <span className="min-w-0 flex-1">
                          <span className="block text-xs font-semibold truncate">{item.label}</span>
                          <span className="block text-[11px] text-[#737775] truncate">{item.hint}</span>
                        </span>
                        {isCurrent ? (
                          <span className="text-[10px] font-bold text-academic-green-dark bg-academic-green-light px-1.5 py-0.5 rounded">
                            You are here
                          </span>
                        ) : (
                          <ArrowRight className="w-3.5 h-3.5 text-[#B4B4B0] opacity-0 -translate-x-1 group-data-[selected=true]:opacity-100 group-data-[selected=true]:translate-x-0 transition-all" />
                        )}
                      </Command.Item>
                    );
                  })}
                </Command.Group>

                <Command.Group
                  heading="Account"
                  className="mt-1 [&_[cmdk-group-heading]]:px-3 [&_[cmdk-group-heading]]:pt-2 [&_[cmdk-group-heading]]:pb-1.5 [&_[cmdk-group-heading]]:text-[10px] [&_[cmdk-group-heading]]:font-bold [&_[cmdk-group-heading]]:uppercase [&_[cmdk-group-heading]]:tracking-wider [&_[cmdk-group-heading]]:text-[#9A9C9A]"
                >
                  <Command.Item value="Change password" keywords={['security', 'account']} onSelect={() => run(onChangePassword)} className={itemClass}>
                    <span className="w-8 h-8 rounded-lg bg-[#F7F7F4] border border-[#ECECE8] flex items-center justify-center shrink-0">
                      <KeyRound className="w-4 h-4" />
                    </span>
                    <span className="text-xs font-semibold">Change password</span>
                  </Command.Item>
                  <Command.Item value="Sign out" keywords={['logout', 'log out', 'exit']} onSelect={() => run(onSignOut)} className={itemClass}>
                    <span className="w-8 h-8 rounded-lg bg-jit-red-light border border-jit-red/15 text-jit-red flex items-center justify-center shrink-0">
                      <LogOut className="w-4 h-4" />
                    </span>
                    <span className="text-xs font-semibold text-jit-red">Sign out</span>
                  </Command.Item>
                </Command.Group>
              </Command.List>

              <div className="flex items-center gap-4 px-4 py-2.5 border-t border-[#ECECE8] bg-[#FBFBFA] text-[10px] text-[#737775]">
                <span className="flex items-center gap-1.5">
                  <kbd className="font-semibold bg-white border border-[#E2E2DE] rounded px-1">↑</kbd>
                  <kbd className="font-semibold bg-white border border-[#E2E2DE] rounded px-1">↓</kbd>
                  move
                </span>
                <span className="flex items-center gap-1.5">
                  <kbd className="font-semibold bg-white border border-[#E2E2DE] rounded px-1 inline-flex items-center">
                    <CornerDownLeft className="w-2.5 h-2.5" />
                  </kbd>
                  open
                </span>
                <span className="ml-auto">
                  Open anytime with <kbd className="font-semibold bg-white border border-[#E2E2DE] rounded px-1">{PALETTE_SHORTCUT}</kbd>
                </span>
              </div>
            </Command>
          </motion.div>
        </motion.div>
      )}
    </AnimatePresence>
  );
};
