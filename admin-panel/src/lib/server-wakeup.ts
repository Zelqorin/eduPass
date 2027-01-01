import { useSyncExternalStore } from "react";

export const SERVER_REQUEST_TIMEOUT_MS = 70_000;
export const SERVER_WAKEUP_DELAY_MS = 3_000;

let activeRequests = 0;
let wakeupTimer: ReturnType<typeof setTimeout> | null = null;
let isServerWakingUp = false;

const listeners = new Set<() => void>();

function notify(): void {
  listeners.forEach((listener) => listener());
}

function setWakingUp(next: boolean): void {
  if (isServerWakingUp === next) return;
  isServerWakingUp = next;
  notify();
}

export function beginServerRequest(): void {
  activeRequests += 1;
  if (activeRequests === 1) {
    if (wakeupTimer !== null) {
      clearTimeout(wakeupTimer);
    }
    wakeupTimer = setTimeout(() => {
      wakeupTimer = null;
      if (activeRequests > 0) {
        setWakingUp(true);
      }
    }, SERVER_WAKEUP_DELAY_MS);
  }
}

export function endServerRequest(): void {
  if (activeRequests > 0) {
    activeRequests -= 1;
  }
  if (activeRequests === 0) {
    if (wakeupTimer !== null) {
      clearTimeout(wakeupTimer);
      wakeupTimer = null;
    }
    setWakingUp(false);
  }
}

function subscribeServerWakeup(listener: () => void): () => void {
  listeners.add(listener);
  return () => {
    listeners.delete(listener);
  };
}

function getServerWakeupSnapshot(): boolean {
  return isServerWakingUp;
}

export function useServerWakingUp(): boolean {
  return useSyncExternalStore(
    subscribeServerWakeup,
    getServerWakeupSnapshot,
    () => false
  );
}
