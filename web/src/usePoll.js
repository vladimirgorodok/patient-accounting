import { useEffect, useRef } from 'react';

/** Re-run a read-only loader periodically and whenever the tab becomes visible
 *  again, so data written from another device (APK/PWA) shows up without reload. */
export function usePoll(fn, ms = 3000) {
  const ref = useRef(fn);
  ref.current = fn;
  useEffect(() => {
    const tick = () => {
      if (!document.hidden) ref.current?.();
    };
    const id = setInterval(tick, ms);
    const onVisible = () => {
      if (!document.hidden) ref.current?.();
    };
    window.addEventListener('focus', tick);
    document.addEventListener('visibilitychange', onVisible);
    return () => {
      clearInterval(id);
      window.removeEventListener('focus', tick);
      document.removeEventListener('visibilitychange', onVisible);
    };
  }, [ms]);
}
