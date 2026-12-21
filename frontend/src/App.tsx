import { FormEvent, useCallback, useEffect, useMemo, useState } from 'react'
import {
  Activity, ArrowDownRight, ArrowRight, ArrowUpRight, Bell, ChevronDown,
  CircleDot, Clock3, Flame, LayoutDashboard, LogIn, LogOut, Menu,
  MessageCircle, Radio, Shield, Sparkles, Target, Trophy, Wifi, X,
} from 'lucide-react'
import {
  authenticate, getBalls, getHealth, getInnings, getMatches, getScoreboard,
  submitPrediction, type Ball, type Innings, type Match, type Scoreboard,
} from './services/api'

type HealthState = 'checking' | 'online' | 'offline'
type User = { email: string; role: 'ADMIN' | 'FAN' }

const initials = (team: string) => team.split(/\s+/).map((part) => part[0]).join('').slice(0, 3).toUpperCase()
const formatDate = (value: string) => new Date(value).toLocaleString([], { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' })

function App() {
  const [health, setHealth] = useState<HealthState>('checking')
  const [matches, setMatches] = useState<Match[]>([])
  const [selectedMatch, setSelectedMatch] = useState<Match | null>(null)
  const [innings, setInnings] = useState<Innings[]>([])
  const [selectedInnings, setSelectedInnings] = useState<Innings | null>(null)
  const [scoreboard, setScoreboard] = useState<Scoreboard | null>(null)
  const [balls, setBalls] = useState<Ball[]>([])
  const [user, setUser] = useState<User | null>(() => {
    const saved = localStorage.getItem('krikbuzz_user')
    return saved ? JSON.parse(saved) as User : null
  })
  const [authOpen, setAuthOpen] = useState(false)
  const [authMode, setAuthMode] = useState<'login' | 'register'>('login')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [authError, setAuthError] = useState('')
  const [authBusy, setAuthBusy] = useState(false)
  const [prediction, setPrediction] = useState('12')
  const [predictionMessage, setPredictionMessage] = useState('')
  const [mobileNav, setMobileNav] = useState(false)
  const [refreshing, setRefreshing] = useState(false)

  const loadMatches = useCallback(async () => {
    try {
      const data = await getMatches()
      setMatches(data)
      setHealth('online')
      setSelectedMatch((current) => current ? data.find((match) => match.id === current.id) ?? data[0] ?? null : data[0] ?? null)
    } catch {
      setHealth('offline')
    }
  }, [])

  const loadMatchData = useCallback(async (match: Match) => {
    try {
      const inningsData = await getInnings(match.id)
      setInnings(inningsData)
      const currentInnings = inningsData.length ? inningsData[inningsData.length - 1] : null
      setSelectedInnings(currentInnings)
      if (currentInnings) {
        const [score, feed] = await Promise.all([
          getScoreboard(currentInnings.id),
          getBalls(currentInnings.id),
        ])
        setScoreboard(score)
        setBalls(feed)
      } else {
        setScoreboard(null)
        setBalls([])
      }
    } catch {
      setInnings([])
      setSelectedInnings(null)
      setScoreboard(null)
      setBalls([])
    }
  }, [])

  useEffect(() => {
    getHealth().then(() => setHealth('online')).catch(() => setHealth('offline'))
    void loadMatches()
  }, [loadMatches])

  useEffect(() => {
    if (selectedMatch) void loadMatchData(selectedMatch)
  }, [selectedMatch, loadMatchData])

  useEffect(() => {
    if (!selectedMatch) return
    const base = import.meta.env.VITE_WS_BASE_URL || 'ws://localhost:8080'
    const socket = new WebSocket(`${base}/ws?matchId=${selectedMatch.id}&since=0`)
    socket.onmessage = (event) => {
      try {
        const payload = JSON.parse(event.data) as Record<string, unknown>
        if (payload.type === 'BALL_UPDATE' || payload.type === 'BALL_REPLAY') {
          if (selectedInnings && Number(payload.inningsId) === selectedInnings.id) {
            void getScoreboard(selectedInnings.id).then(setScoreboard).catch(() => undefined)
            void getBalls(selectedInnings.id).then(setBalls).catch(() => undefined)
          } else {
            void loadMatchData(selectedMatch)
          }
        }
      } catch {
        // Ignore non-JSON heartbeat or connection messages.
      }
    }
    return () => socket.close()
  }, [selectedMatch, selectedInnings, loadMatchData])

  const latestBalls = useMemo(() => [...balls].reverse().slice(0, 8), [balls])
  const isLive = selectedMatch?.status?.toUpperCase() === 'LIVE' || selectedMatch?.status?.toUpperCase() === 'IN_PROGRESS'

  async function handleAuth(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setAuthBusy(true)
    setAuthError('')
    try {
      const result = await authenticate(authMode, email.trim(), password)
      localStorage.setItem('krikbuzz_token', result.accessToken)
      const nextUser = { email: result.email, role: result.role }
      localStorage.setItem('krikbuzz_user', JSON.stringify(nextUser))
      setUser(nextUser)
      setAuthOpen(false)
      setPassword('')
    } catch (error) {
      setAuthError('Unable to authenticate. Check your details and ensure the backend is running.')
    } finally {
      setAuthBusy(false)
    }
  }

  function logout() {
    localStorage.removeItem('krikbuzz_token')
    localStorage.removeItem('krikbuzz_user')
    setUser(null)
  }

  async function handlePrediction(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!selectedInnings) return
    setPredictionMessage('')
    try {
      await submitPrediction(selectedInnings.id, Number(prediction))
      setPredictionMessage('Prediction submitted! It will lock when the over begins.')
    } catch (error) {
      setPredictionMessage('Could not submit. Sign in as a FAN and check whether this over has already started.')
    }
  }

  async function refresh() {
    setRefreshing(true)
    if (selectedMatch) await loadMatchData(selectedMatch)
    await loadMatches()
    setRefreshing(false)
  }

  return (
    <div className="min-h-screen bg-[#070b13] text-slate-100">
      <div className="pointer-events-none fixed inset-0 overflow-hidden">
        <div className="absolute -left-40 top-20 h-96 w-96 rounded-full bg-lime-400/[0.06] blur-[120px]" />
        <div className="absolute right-0 top-0 h-[32rem] w-[32rem] rounded-full bg-cyan-500/[0.05] blur-[140px]" />
      </div>

      <header className="sticky top-0 z-40 border-b border-white/[0.07] bg-[#080d17]/90 backdrop-blur-xl">
        <div className="mx-auto flex h-[76px] max-w-[1440px] items-center justify-between px-4 sm:px-6 lg:px-8">
          <div className="flex items-center gap-3">
            <button className="rounded-xl border border-white/10 p-2 text-slate-300 lg:hidden" onClick={() => setMobileNav(!mobileNav)} aria-label="Toggle navigation"><Menu size={19} /></button>
            <a href="/" className="flex items-center gap-2.5">
              <span className="grid h-10 w-10 place-items-center rounded-2xl bg-lime-300 text-slate-950 shadow-lg shadow-lime-300/20"><Activity size={22} strokeWidth={2.8} /></span>
              <span className="text-[19px] font-black tracking-[-0.06em]">KRIK<span className="text-lime-300">BUZZ</span><span className="ml-1.5 align-top text-[9px] font-extrabold tracking-[0.22em] text-slate-500">LIVE</span></span>
            </a>
          </div>

          <nav className="hidden items-center gap-8 text-[13px] font-semibold text-slate-400 lg:flex">
            <a className="text-lime-300" href="#matches">Match centre</a>
            <a className="transition hover:text-white" href="#predictions">Predictions</a>
            <a className="transition hover:text-white" href="#fan-zone">Fan zone</a>
          </nav>

          <div className="flex items-center gap-3">
            <div className="hidden items-center gap-2 rounded-full border border-white/[0.08] bg-white/[0.03] px-3 py-2 text-[11px] font-semibold text-slate-400 sm:flex">
              <span className={`h-1.5 w-1.5 rounded-full ${health === 'online' ? 'bg-lime-300 shadow-[0_0_10px_#bef264]' : health === 'offline' ? 'bg-rose-400' : 'bg-amber-300'}`} />
              API {health}
            </div>
            {user ? (
              <div className="flex items-center gap-2">
                <span className="hidden max-w-36 truncate text-xs text-slate-300 sm:block">{user.email}</span>
                <span className="rounded-lg border border-lime-300/20 bg-lime-300/10 px-2 py-1 text-[10px] font-black tracking-wider text-lime-200">{user.role}</span>
                <button onClick={logout} className="rounded-xl border border-white/10 p-2 text-slate-300 transition hover:bg-white/10" aria-label="Sign out"><LogOut size={16} /></button>
              </div>
            ) : (
              <button onClick={() => { setAuthMode('login'); setAuthOpen(true) }} className="flex items-center gap-2 rounded-xl bg-lime-300 px-4 py-2.5 text-xs font-black text-slate-950 transition hover:bg-lime-200"><LogIn size={15} /> Sign in</button>
            )}
          </div>
        </div>
        {mobileNav && <div className="border-t border-white/10 px-5 py-4 text-sm text-slate-300 lg:hidden"><div className="flex gap-6"><a href="#matches" onClick={() => setMobileNav(false)}>Match centre</a><a href="#predictions" onClick={() => setMobileNav(false)}>Predictions</a><a href="#fan-zone" onClick={() => setMobileNav(false)}>Fan zone</a></div></div>}
      </header>

      <main className="relative mx-auto max-w-[1440px] px-4 pb-16 pt-8 sm:px-6 lg:px-8">
        <section className="mb-8 flex flex-col justify-between gap-5 md:flex-row md:items-end">
          <div>
            <div className="mb-3 flex items-center gap-2 text-[10px] font-black uppercase tracking-[0.28em] text-lime-300"><span className="h-px w-7 bg-lime-300" /> The pulse of every innings</div>
            <h1 className="max-w-3xl text-3xl font-black leading-[1.08] tracking-[-0.055em] sm:text-5xl">Cricket, closer to <span className="text-lime-300">every moment.</span></h1>
            <p className="mt-3 max-w-2xl text-sm leading-6 text-slate-400">Live scores, ball-by-ball action and fan predictions — all moving with the match.</p>
          </div>
          <button onClick={() => void refresh()} className="inline-flex items-center justify-center gap-2 self-start rounded-xl border border-white/10 bg-white/[0.04] px-4 py-3 text-xs font-bold text-slate-300 transition hover:bg-white/[0.08] md:self-auto"><Activity size={15} className={refreshing ? 'animate-spin' : ''} /> Refresh match data</button>
        </section>

        <section id="matches" className="grid gap-5 xl:grid-cols-[minmax(0,1.7fr)_minmax(300px,0.8fr)]">
          <div className="overflow-hidden rounded-[28px] border border-white/[0.09] bg-[#101827]/90 shadow-2xl shadow-black/20">
            <div className="flex flex-wrap items-center justify-between gap-3 border-b border-white/[0.07] px-5 py-4 sm:px-7">
              <div className="flex items-center gap-2"><Radio size={16} className="text-lime-300" /><span className="text-xs font-black uppercase tracking-[0.2em] text-slate-300">Match centre</span></div>
              <span className="rounded-full border border-white/10 px-3 py-1 text-[10px] font-bold text-slate-500">{matches.length} MATCHES</span>
            </div>

            {selectedMatch ? (
              <div className="p-5 sm:p-8">
                <div className="flex flex-wrap items-center justify-between gap-3">
                  <div className="flex items-center gap-2">
                    <span className={`flex items-center gap-2 rounded-full px-3 py-1.5 text-[10px] font-black tracking-widest ${isLive ? 'bg-rose-500/10 text-rose-300' : 'bg-white/[0.06] text-slate-400'}`}>{isLive && <span className="h-1.5 w-1.5 animate-pulse rounded-full bg-rose-400" />}{selectedMatch.status}</span>
                    <span className="text-[10px] font-bold uppercase tracking-wider text-slate-500">{selectedMatch.matchType}</span>
                  </div>
                  <span className="text-xs text-slate-500">{selectedMatch.venue}</span>
                </div>

                <div className="mt-9 grid grid-cols-[1fr_auto_1fr] items-center gap-3 sm:gap-8">
                  <div className="min-w-0 text-center">
                    <div className="mx-auto mb-3 grid h-16 w-16 place-items-center rounded-[22px] border border-blue-300/20 bg-blue-400/10 text-lg font-black text-blue-100 sm:h-20 sm:w-20 sm:text-xl">{initials(selectedMatch.team1)}</div>
                    <h2 className="truncate text-base font-extrabold sm:text-xl">{selectedMatch.team1}</h2>
                    {scoreboard?.battingTeam === selectedMatch.team1 && <p className="mt-2 text-2xl font-black tracking-tight sm:text-3xl">{scoreboard.totalRuns}/{scoreboard.wickets}<span className="ml-2 text-xs font-semibold text-slate-500">({scoreboard.overs})</span></p>}
                  </div>
                  <div className="text-center"><span className="text-[10px] font-black tracking-[0.3em] text-slate-600">VS</span><div className="mx-auto my-3 h-px w-10 bg-white/10" /><span className="text-[10px] font-bold text-lime-300">{selectedInnings ? `INNINGS ${selectedInnings.inningsNumber}` : 'MATCH'}</span></div>
                  <div className="min-w-0 text-center">
                    <div className="mx-auto mb-3 grid h-16 w-16 place-items-center rounded-[22px] border border-emerald-300/20 bg-emerald-400/10 text-lg font-black text-emerald-100 sm:h-20 sm:w-20 sm:text-xl">{initials(selectedMatch.team2)}</div>
                    <h2 className="truncate text-base font-extrabold sm:text-xl">{selectedMatch.team2}</h2>
                    {scoreboard?.battingTeam === selectedMatch.team2 && <p className="mt-2 text-2xl font-black tracking-tight sm:text-3xl">{scoreboard.totalRuns}/{scoreboard.wickets}<span className="ml-2 text-xs font-semibold text-slate-500">({scoreboard.overs})</span></p>}
                  </div>
                </div>

                <div className="mt-8 grid grid-cols-3 divide-x divide-white/[0.07] rounded-2xl border border-white/[0.07] bg-black/20 py-4 text-center">
                  <Metric label="Run rate" value={scoreboard ? scoreboard.runRate.toFixed(2) : '—'} />
                  <Metric label="Legal balls" value={scoreboard ? String(scoreboard.legalBalls) : '—'} />
                  <Metric label="Venue" value={selectedMatch.venue || 'TBC'} small />
                </div>
                {scoreboard && <div className="mt-4 flex items-center justify-between text-xs text-slate-500"><span>{scoreboard.battingTeam} batting</span><span>{scoreboard.totalRuns} runs · {scoreboard.wickets} wickets</span></div>}
              </div>
            ) : (
              <div className="p-10 text-center"><div className="mx-auto grid h-14 w-14 place-items-center rounded-2xl bg-white/5 text-slate-500"><CircleDot /></div><h2 className="mt-4 text-lg font-bold">No matches found</h2><p className="mt-2 text-sm text-slate-500">Create a match from the backend admin tools to see it here.</p></div>
            )}
          </div>

          <aside className="flex flex-col gap-4">
            <div className="rounded-[24px] border border-white/[0.09] bg-[#101827]/90 p-5">
              <div className="mb-4 flex items-center justify-between"><h3 className="text-xs font-black uppercase tracking-[0.18em] text-slate-300">Your fixtures</h3><Clock3 size={16} className="text-slate-500" /></div>
              <div className="space-y-2">
                {matches.slice(0, 5).map((match) => (
                  <button key={match.id} onClick={() => setSelectedMatch(match)} className={`w-full rounded-xl border p-3 text-left transition ${selectedMatch?.id === match.id ? 'border-lime-300/30 bg-lime-300/[0.07]' : 'border-white/[0.06] bg-white/[0.02] hover:bg-white/[0.05]'}`}>
                    <div className="flex items-center justify-between gap-2"><span className="truncate text-xs font-bold text-slate-200">{match.team1} <span className="text-slate-600">vs</span> {match.team2}</span><span className="text-[9px] font-black uppercase text-slate-500">{match.status}</span></div>
                    <p className="mt-1 text-[10px] text-slate-500">{formatDate(match.startTime)} · {match.matchType}</p>
                  </button>
                ))}
                {!matches.length && <p className="rounded-xl border border-dashed border-white/10 p-4 text-xs leading-5 text-slate-500">Your match list will appear here once the API has match records.</p>}
              </div>
            </div>
            <div className="rounded-[24px] border border-lime-300/15 bg-gradient-to-br from-lime-300/[0.09] to-transparent p-5">
              <div className="flex items-center gap-2 text-lime-200"><Sparkles size={16} /><h3 className="text-xs font-black uppercase tracking-[0.18em]">Fan advantage</h3></div>
              <p className="mt-3 text-sm font-semibold leading-6 text-slate-200">Read the game. Call the over. Own the leaderboard.</p>
              <p className="mt-2 text-xs leading-5 text-slate-500">Make your over prediction before the first delivery locks it in.</p>
              <a href="#predictions" className="mt-4 inline-flex items-center gap-2 text-xs font-black text-lime-300">Make a prediction <ArrowRight size={14} /></a>
            </div>
          </aside>
        </section>

        <section className="mt-6 grid gap-5 lg:grid-cols-[1.25fr_0.75fr]">
          <div className="rounded-[26px] border border-white/[0.09] bg-[#101827]/90 p-5 sm:p-7">
            <div className="mb-5 flex items-center justify-between"><div><p className="text-[10px] font-black uppercase tracking-[0.2em] text-lime-300">Live feed</p><h2 className="mt-1 text-lg font-extrabold">Ball-by-ball action</h2></div><span className="flex items-center gap-1.5 text-[10px] font-bold text-emerald-300"><Wifi size={13} /> REALTIME</span></div>
            {latestBalls.length ? <div className="space-y-2">{latestBalls.map((ball) => <div key={ball.id} className="flex items-center gap-3 rounded-xl border border-white/[0.06] bg-black/15 px-3 py-3"><div className={`grid h-10 w-10 shrink-0 place-items-center rounded-xl text-sm font-black ${ball.wicket ? 'bg-rose-400/10 text-rose-300' : ball.runs + ball.extraRuns >= 4 ? 'bg-lime-300/10 text-lime-200' : 'bg-white/[0.06] text-slate-200'}`}>{ball.wicket ? 'W' : ball.runs + ball.extraRuns}</div><div className="min-w-0 flex-1"><p className="truncate text-xs font-bold text-slate-200">{ball.batter} <span className="font-normal text-slate-500">vs {ball.bowler}</span></p><p className="mt-1 truncate text-[10px] text-slate-500">{ball.commentary || (ball.wicket ? 'Wicket!' : 'Delivery recorded')}</p></div><span className="shrink-0 text-[10px] font-bold text-slate-500">{ball.overNumber}.{ball.ballInOver}</span></div>)}</div> : <div className="rounded-2xl border border-dashed border-white/10 p-8 text-center text-xs text-slate-500">Ball updates will appear here as the innings progresses.</div>}
          </div>

          <div id="predictions" className="rounded-[26px] border border-white/[0.09] bg-[#101827]/90 p-5 sm:p-7">
            <div className="flex items-center gap-2 text-lime-300"><Target size={17} /><span className="text-[10px] font-black uppercase tracking-[0.2em]">Over predictor</span></div>
            <h2 className="mt-3 text-xl font-extrabold">Call the next over.</h2>
            <p className="mt-2 text-xs leading-5 text-slate-500">One prediction per fan, per over. Predictions lock on the first delivery.</p>
            <form onSubmit={(event) => void handlePrediction(event)} className="mt-6">
              <label htmlFor="predictedRuns" className="mb-2 block text-[11px] font-bold text-slate-400">Predicted total runs</label>
              <div className="flex gap-2"><input id="predictedRuns" type="number" min="0" max="100" value={prediction} onChange={(event) => setPrediction(event.target.value)} className="min-w-0 flex-1 rounded-xl border border-white/10 bg-black/20 px-4 py-3 text-lg font-black text-white outline-none transition focus:border-lime-300/50" /><button type="submit" disabled={!selectedInnings || !user || user.role !== 'FAN'} className="rounded-xl bg-lime-300 px-4 py-3 text-xs font-black text-slate-950 transition hover:bg-lime-200 disabled:cursor-not-allowed disabled:opacity-40">Predict</button></div>
            </form>
            {!user && <button onClick={() => { setAuthMode('login'); setAuthOpen(true) }} className="mt-3 text-[11px] font-bold text-lime-300 hover:text-lime-200">Sign in as a fan to predict <ArrowUpRight size={12} className="inline" /></button>}
            {user?.role === 'ADMIN' && <p className="mt-3 text-[11px] text-amber-300">Admin accounts cannot submit fan predictions.</p>}
            {predictionMessage && <p className="mt-3 rounded-xl bg-white/[0.05] p-3 text-xs leading-5 text-slate-300">{predictionMessage}</p>}
            {!selectedInnings && <p className="mt-3 text-[11px] text-slate-500">Select a match with an innings to enable predictions.</p>}
          </div>
        </section>

        <section id="fan-zone" className="mt-6 grid gap-4 md:grid-cols-3">
          <InfoCard icon={<Trophy size={17} />} title="Prediction leaderboard" description="Points are earned for exact and near-exact over calls." tag="Scoring engine ready" />
          <InfoCard icon={<MessageCircle size={17} />} title="Fan zone chat" description="A shared match conversation with moderation is coming next." tag="Backend in progress" />
          <InfoCard icon={<Sparkles size={17} />} title="Ask the match" description="Get context-aware answers from the live match data." tag="AI feature planned" />
        </section>

        <footer className="mt-12 flex flex-col justify-between gap-3 border-t border-white/[0.07] pt-6 text-[10px] font-semibold uppercase tracking-[0.16em] text-slate-600 sm:flex-row"><span>Krikbuzz Live · Every ball tells a story</span><span>Built for the fans · Powered by live data</span></footer>
      </main>

      {authOpen && <div className="fixed inset-0 z-50 grid place-items-center bg-black/70 p-4 backdrop-blur-sm" onClick={() => setAuthOpen(false)}>
        <div className="w-full max-w-md rounded-[28px] border border-white/10 bg-[#111a29] p-6 shadow-2xl" onClick={(event) => event.stopPropagation()}>
          <div className="mb-6 flex items-start justify-between"><div><p className="text-[10px] font-black uppercase tracking-[0.2em] text-lime-300">Welcome to the fan zone</p><h2 className="mt-2 text-2xl font-black">{authMode === 'login' ? 'Sign in' : 'Create your account'}</h2></div><button onClick={() => setAuthOpen(false)} className="rounded-xl p-2 text-slate-400 hover:bg-white/5" aria-label="Close"><X size={18} /></button></div>
          <form onSubmit={(event) => void handleAuth(event)} className="space-y-4">
            <div><label htmlFor="email" className="mb-2 block text-xs font-bold text-slate-400">Email</label><input id="email" type="email" required value={email} onChange={(event) => setEmail(event.target.value)} className="w-full rounded-xl border border-white/10 bg-black/20 px-4 py-3 text-sm outline-none focus:border-lime-300/50" placeholder="you@example.com" /></div>
            <div><label htmlFor="password" className="mb-2 block text-xs font-bold text-slate-400">Password</label><input id="password" type="password" minLength={8} required value={password} onChange={(event) => setPassword(event.target.value)} className="w-full rounded-xl border border-white/10 bg-black/20 px-4 py-3 text-sm outline-none focus:border-lime-300/50" placeholder="At least 8 characters" /></div>
            {authError && <p role="alert" className="rounded-xl bg-rose-400/10 p-3 text-xs text-rose-300">{authError}</p>}
            <button disabled={authBusy} className="w-full rounded-xl bg-lime-300 py-3 text-sm font-black text-slate-950 transition hover:bg-lime-200 disabled:opacity-50">{authBusy ? 'Please wait…' : authMode === 'login' ? 'Sign in securely' : 'Create FAN account'}</button>
          </form>
          <p className="mt-5 text-center text-xs text-slate-500">{authMode === 'login' ? 'New to Krikbuzz?' : 'Already registered?'} <button onClick={() => { setAuthMode(authMode === 'login' ? 'register' : 'login'); setAuthError('') }} className="font-bold text-lime-300">{authMode === 'login' ? 'Create account' : 'Sign in'}</button></p>
        </div>
      </div>}
    </div>
  )
}

function Metric({ label, value, small = false }: { label: string; value: string; small?: boolean }) {
  return <div className="px-2"><p className="text-[9px] font-bold uppercase tracking-[0.16em] text-slate-500">{label}</p><p className={`mt-1 truncate font-black text-slate-100 ${small ? 'text-xs' : 'text-lg'}`}>{value}</p></div>
}

function InfoCard({ icon, title, description, tag }: { icon: React.ReactNode; title: string; description: string; tag: string }) {
  return <article className="rounded-2xl border border-white/[0.08] bg-[#101827]/80 p-5"><div className="mb-3 flex h-9 w-9 items-center justify-center rounded-xl bg-lime-300/10 text-lime-300">{icon}</div><h3 className="text-sm font-extrabold">{title}</h3><p className="mt-2 text-xs leading-5 text-slate-500">{description}</p><p className="mt-4 text-[9px] font-black uppercase tracking-wider text-lime-300/70">{tag}</p></article>
}

export default App
