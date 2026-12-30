import { ApiException } from "../api/client";
import { listNotifications } from "../api/notifications";
import type { NotificationDto } from "../api/types";

const POLL_INTERVAL_MS = 30_000;

// requestedAt (monotonic ms when the fetch started) lets callers drop stale snapshots.
type UnreadListener = (unread: NotificationDto[], requestedAt: number) => void;

let stopCurrent: (() => void) | null = null;

/**
 * Starts polling unread notifications every 30 s while the tab is visible.
 * Calling start() again while already running is a no-op (idempotent).
 */
export function start(onUnread: UnreadListener): void {
  if (stopCurrent !== null) return;

  let stopped = false;
  let inFlight = false;
  let refreshPending = false;
  let timerId: number | undefined;

  const clearTimer = (): void => {
    if (timerId !== undefined) {
      window.clearInterval(timerId);
      timerId = undefined;
    }
  };

  const tick = async (): Promise<void> => {
    if (stopped || document.visibilityState !== "visible") return;
    if (inFlight) {
      refreshPending = true;
      return;
    }

    inFlight = true;
    const requestedAt = performance.now();
    try {
      const unread = await listNotifications(true);
      if (!stopped) onUnread(unread, requestedAt);
    } catch (error) {
      if (!stopped && error instanceof ApiException && error.status === 401) {
        stop();
        return;
      }
      // Other failures (network, 5xx): keep the last count and retry on a later tick.
    } finally {
      inFlight = false;
      if (!stopped && refreshPending) {
        refreshPending = false;
        void tick();
      }
    }
  };

  const startTimer = (): void => {
    if (stopped || timerId !== undefined || document.visibilityState !== "visible") return;
    void tick();
    timerId = window.setInterval(() => {
      void tick();
    }, POLL_INTERVAL_MS);
  };

  const onVisibilityChange = (): void => {
    if (document.visibilityState === "visible") {
      startTimer();
    } else {
      clearTimer();
      refreshPending = false;
    }
  };

  const stopSession = (): void => {
    stopped = true;
    refreshPending = false;
    clearTimer();
    document.removeEventListener("visibilitychange", onVisibilityChange);
    if (stopCurrent === stopSession) stopCurrent = null;
  };

  stopCurrent = stopSession;
  document.addEventListener("visibilitychange", onVisibilityChange);
  startTimer();
}

/** Stops polling, clears the interval and removes the visibilitychange listener. */
export function stop(): void {
  stopCurrent?.();
}
