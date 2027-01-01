import { Loader2 } from "lucide-react";
import { useServerWakingUp } from "@/lib/server-wakeup";

export function ServerWakeupBanner() {
  const isWakingUp = useServerWakingUp();

  if (!isWakingUp) return null;

  return (
    <div
      role="status"
      aria-live="polite"
      className="fixed inset-0 z-[100] flex items-center justify-center bg-slate-900/25 px-4 backdrop-blur-[2px]"
    >
      <div className="w-full max-w-md rounded-2xl border border-border bg-card p-6 text-center shadow-xl">
        <div className="mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-full bg-accent text-primary">
          <Loader2 className="h-6 w-6 animate-spin" aria-hidden="true" />
        </div>
        <h2 className="text-base font-semibold text-foreground">
          Waking up the server
        </h2>
        <p className="mt-2 text-sm leading-relaxed text-muted-foreground">
          The backend is waking up from sleep mode (this usually takes 30–60
          seconds during late-night hours). Hang tight—your page will load
          automatically within 1–2 minutes.
        </p>
      </div>
    </div>
  );
}
