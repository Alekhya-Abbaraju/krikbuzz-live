import { useEffect, useState } from 'react'
import { Activity, ArrowUpRight, Bot, CircleDot, MessageCircle, Trophy, Wifi } from 'lucide-react'
import { getHealth } from './services/api'

type HealthState = 'checking' | 'online' | 'offline'

function App() {
  const [health, setHealth] = useState<HealthState>('checking')

  useEffect(() => {
    getHealth()
      .then(() => setHealth('online'))
      .catch(() => setHealth('offline'))
  }, [])

  return (
    <main className="min-h-screen bg-[#090d18] text-slate-100">
      <header className="border-b border-white/10 bg-[#0d1423]/90">
        <div className="mx-auto flex max-w-7xl items-center justify-between px-5 py-4">
          <a className="flex items-center gap-2 text-xl font-black tracking-tight" href="/">
            <span className="grid h-9 w-9 place-items-center rounded-xl bg-lime-400 text-slate-950">
              <Activity size={21} />
            </span>
            KRIK<span className="text-lime-400">BUZZ</span>
            <span className="ml-1 rounded-md border border-lime-400/30 px-2 py-1 text-[10px] font-bold tracking-[0.2em] text-lime-300">LIVE</span>
          </a>
          <div className="flex items-center gap-2 text-xs text-slate-400">
            <span className={`h-2 w-2 rounded-full ${health === 'online' ? 'bg-lime-400' : health === 'offline' ? 'bg-red-400' : 'bg-amber-400'}`} />
            API {health === 'checking' ? 'checking' : health}
          </div>
        </div>
      </header>

      <section className="mx-auto max-w-7xl px-5 pb-16 pt-12">
        <div className="mb-10 max-w-3xl">
          <p className="mb-4 text-xs font-bold uppercase tracking-[0.28em] text-lime-300">Every ball. Every fan. Every moment.</p>
          <h1 className="text-4xl font-black leading-tight tracking-tight sm:text-6xl">
            The match is <span className="text-lime-400">always live.</span>
          </h1>
          <p className="mt-5 max-w-2xl text-base leading-7 text-slate-400">
            Your live cricket match centre for ball-by-ball action, fan predictions,
            real-time conversations and AI-powered match insights.
          </p>
        </div>

        <div className="grid gap-5 lg:grid-cols-[1.5fr_1fr]">
          <section className="rounded-3xl border border-white/10 bg-gradient-to-br from-[#17243a] to-[#101827] p-6 shadow-2xl shadow-black/20 sm:p-8">
            <div className="flex items-center justify-between">
              <span className="flex items-center gap-2 rounded-full bg-red-500/10 px-3 py-1.5 text-xs font-bold text-red-300">
                <span className="h-2 w-2 animate-pulse rounded-full bg-red-400" /> LIVE DEMO
              </span>
              <span className="text-xs text-slate-500">MATCH CENTRE · DEMO</span>
            </div>
            <div className="mt-10 grid grid-cols-[1fr_auto_1fr] items-center gap-4 text-center">
              <div>
                <div className="mx-auto mb-3 grid h-16 w-16 place-items-center rounded-2xl bg-blue-500/15 text-2xl font-black text-blue-200">IN</div>
                <h2 className="font-bold">India</h2>
                <p className="mt-1 text-xs text-slate-500">Home</p>
              </div>
              <div>
                <p className="text-xs font-semibold uppercase tracking-widest text-slate-500">VS</p>
                <p className="mt-2 text-xs text-lime-300">Coming online</p>
              </div>
              <div>
                <div className="mx-auto mb-3 grid h-16 w-16 place-items-center rounded-2xl bg-emerald-500/15 text-2xl font-black text-emerald-200">AU</div>
                <h2 className="font-bold">Australia</h2>
                <p className="mt-1 text-xs text-slate-500">Away</p>
              </div>
            </div>
            <div className="mt-9 rounded-2xl border border-dashed border-white/15 bg-black/10 p-5 text-center">
              <p className="text-sm font-semibold text-slate-300">Live score engine is being built</p>
              <p className="mt-2 text-xs leading-5 text-slate-500">The always-live simulator and persistent ball feed will appear here in the next milestone.</p>
            </div>
          </section>

          <section className="grid gap-4 sm:grid-cols-2 lg:grid-cols-1">
            <Feature icon={<CircleDot />} title="Ball-by-ball" description="Follow every delivery with ordered live updates." />
            <Feature icon={<Trophy />} title="Predict & win" description="Predict the next over and climb the leaderboard." />
            <Feature icon={<MessageCircle />} title="Fan zone" description="Chat with other fans in real time." />
            <Feature icon={<Bot />} title="Ask the match" description="Get answers grounded in match statistics." />
          </section>
        </div>

        <div className="mt-8 flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-white/10 bg-white/[0.03] p-5">
          <div className="flex items-center gap-3">
            <Wifi className="text-lime-300" />
            <div>
              <p className="text-sm font-semibold">Realtime match experience</p>
              <p className="mt-1 text-xs text-slate-500">WebSocket connection will be enabled with the live simulator.</p>
            </div>
          </div>
          <span className="flex items-center gap-2 text-xs font-semibold text-slate-400">Project scaffold <ArrowUpRight size={14} /></span>
        </div>
      </section>
    </main>
  )
}

function Feature({ icon, title, description }: { icon: React.ReactNode; title: string; description: string }) {
  return (
    <article className="rounded-2xl border border-white/10 bg-[#111a2a] p-5">
      <div className="mb-4 grid h-10 w-10 place-items-center rounded-xl bg-lime-400/10 text-lime-300">{icon}</div>
      <h3 className="font-bold">{title}</h3>
      <p className="mt-2 text-sm leading-6 text-slate-400">{description}</p>
    </article>
  )
}

export default App
