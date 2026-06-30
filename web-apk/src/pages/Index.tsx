import { useCallback, useState } from "react";
import { Download, Smartphone, ShieldCheck, CheckCircle2 } from "lucide-react";

const APK_URL: string = "/scribblescan.apk";
const APK_SIZE: string = "14.5 MB";

const Index = () => {
  const [started, setStarted] = useState<boolean>(false);

  const handleDownload = useCallback(() => {
    setStarted(true);
  }, []);

  return (
    <div className="relative min-h-screen overflow-hidden bg-[#0b0f17] text-white">
      {/* atmospheric background */}
      <div className="pointer-events-none absolute inset-0">
        <div className="absolute -left-32 -top-32 h-96 w-96 rounded-full bg-amber-500/20 blur-[120px]" />
        <div className="absolute -bottom-40 -right-24 h-96 w-96 rounded-full bg-sky-500/20 blur-[120px]" />
        <div className="absolute left-1/2 top-1/3 h-64 w-64 -translate-x-1/2 rounded-full bg-emerald-500/10 blur-[100px]" />
      </div>

      <div className="relative z-10 mx-auto flex min-h-screen max-w-md flex-col items-center justify-center px-6 py-12">
        <div className="mb-8 flex h-20 w-20 items-center justify-center rounded-3xl bg-gradient-to-br from-amber-400 to-orange-600 shadow-2xl shadow-orange-900/40">
          <Smartphone className="h-10 w-10 text-white" strokeWidth={2.2} />
        </div>

        <h1 className="text-center text-3xl font-bold tracking-tight">ScribbleScan</h1>
        <p className="mt-2 text-center text-sm text-white/60">
          Android app · {APK_SIZE} · Version 1.0
        </p>

        <a
          href={APK_URL}
          download="scribblescan.apk"
          onClick={handleDownload}
          className="group mt-10 flex w-full items-center justify-center gap-3 rounded-2xl bg-gradient-to-br from-amber-400 to-orange-600 px-6 py-4 text-lg font-semibold text-white shadow-xl shadow-orange-900/30 transition active:scale-[0.98]"
        >
          <Download className="h-5 w-5 transition group-hover:translate-y-0.5" />
          Download APK
        </a>

        {started ? (
          <div className="mt-4 flex items-center gap-2 text-sm text-emerald-400">
            <CheckCircle2 className="h-4 w-4" />
            Download started — check your notifications
          </div>
        ) : null}

        {/* install steps */}
        <div className="mt-12 w-full rounded-2xl border border-white/10 bg-white/5 p-5 backdrop-blur">
          <div className="mb-4 flex items-center gap-2 text-sm font-semibold text-white/80">
            <ShieldCheck className="h-4 w-4 text-amber-400" />
            How to install
          </div>
          <ol className="space-y-3 text-sm text-white/70">
            <li className="flex gap-3">
              <span className="flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-white/10 text-xs font-bold text-white">
                1
              </span>
              Open this page on your Android phone and tap the button above.
            </li>
            <li className="flex gap-3">
              <span className="flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-white/10 text-xs font-bold text-white">
                2
              </span>
              Open the downloaded file. Android may ask to allow installing from
              this source — tap Settings and enable it.
            </li>
            <li className="flex gap-3">
              <span className="flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-white/10 text-xs font-bold text-white">
                3
              </span>
              Tap Install, then Open. You're done!
            </li>
          </ol>
        </div>

        <p className="mt-8 text-center text-xs text-white/40">
          If the download doesn't start, long-press the button and choose
          "Download link".
        </p>
      </div>
    </div>
  );
};

export default Index;
