import { useEffect } from 'react';

/**
 * Escape closes the topmost open modal or drawer.
 *
 * Every modal and drawer backdrop carries the `nslb-overlay` class. Escape presses its labelled
 * close button (so a disabled button, e.g. while saving, still blocks closing, and any "discard
 * changes?" check still runs). Without one, it clicks the backdrop, which closes modals that
 * close on an outside click and does nothing for those that do not.
 *
 * Components that handle Escape themselves (dropdowns, the quick-jump palette, confirm dialogs)
 * call preventDefault, and this handler then leaves the event alone.
 */
export function GlobalKeyboard() {
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key !== 'Escape' || e.defaultPrevented) return;
      if (document.querySelector('[data-nslb-layer]')) return;
      const overlays = document.querySelectorAll<HTMLElement>('.nslb-overlay');
      const top = overlays[overlays.length - 1];
      if (!top) return;
      e.preventDefault();
      const close = Array.from(top.querySelectorAll<HTMLButtonElement>('button[aria-label^="Close"]'))
        .find((b) => b.closest('.nslb-overlay') === top);
      if (close) {
        if (!close.disabled) close.click();
        return;
      }
      top.click();
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, []);
  return null;
}
