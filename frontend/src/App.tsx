import { useCallback, useEffect, useRef, useState } from "react";
import type { FormEvent } from "react";
import {
  Activity,
  ArrowRight,
  Clock3,
  LogIn,
  LogOut,
  Menu,
  MessageCircle,
  Radio,
  Sparkles,
  X,
} from "lucide-react";
import ScoringPanel from "./components/admin/ScoringPanel";
import Scoreboard from "./components/match/Scoreboard";
import InfoCard from "./components/common/InfoCard";
import BallFeed from "./components/live/BallFeed";
import PredictionPanel from "./components/predictions/PredictionPanel";
import FanZoneChat from "./components/Chat/FanZoneChat";
import {
  authenticate,
  getBalls,
  getHealth,
  getInnings,
  getMatches,
  getScoreboard,
  type Ball,
  type Innings,
  type Match,
  type Scoreboard as ScoreboardData,
} from "./services/api";
import PredictionLeaderboard from "./components/predictions/PredictionLeaderboard";

type HealthState = "checking" | "online" | "offline";
type User = { email: string; role: "ADMIN" | "FAN" };

const formatDate = (value: string) =>
  new Date(value).toLocaleString([], {
    day: "numeric",
    month: "short",
    hour: "2-digit",
    minute: "2-digit",
  });

function App() {
  const [health, setHealth] = useState<HealthState>("checking");
  const [matches, setMatches] = useState<Match[]>([]);
  const [selectedMatch, setSelectedMatch] = useState<Match | null>(null);
  const [selectedInnings, setSelectedInnings] = useState<Innings | null>(null);
  const [scoreboard, setScoreboard] = useState<ScoreboardData | null>(null);
  const [balls, setBalls] = useState<Ball[]>([]);
  const [user, setUser] = useState<User | null>(() => {
    const saved = localStorage.getItem("krikbuzz_user");
    return saved ? (JSON.parse(saved) as User) : null;
  });
  const [authOpen, setAuthOpen] = useState(false);
  const [authMode, setAuthMode] = useState<"login" | "register">("login");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [authError, setAuthError] = useState("");
  const [authBusy, setAuthBusy] = useState(false);
  const [mobileNav, setMobileNav] = useState(false);
  const [refreshing, setRefreshing] = useState(false);
  const selectedInningsIdRef = useRef<number | null>(null);
  useEffect(() => {
    selectedInningsIdRef.current = selectedInnings?.id ?? null;
  }, [selectedInnings]);
  const loadMatches = useCallback(async () => {
    try {
      const data = await getMatches();
      setMatches(data);
      setHealth("online");
      setSelectedMatch((current) =>
        current
          ? (data.find((match) => match.id === current.id) ?? data[0] ?? null)
          : (data[0] ?? null),
      );
    } catch {
      setHealth("offline");
    }
  }, []);

  const loadMatchData = useCallback(async (match: Match) => {
    try {
      const inningsData = await getInnings(match.id);
      const currentInnings = inningsData.length
        ? inningsData[inningsData.length - 1]
        : null;
      setSelectedInnings(currentInnings);
      if (currentInnings) {
        const [score, feed] = await Promise.all([
          getScoreboard(currentInnings.id),
          getBalls(currentInnings.id),
        ]);
        setScoreboard(score);
        setBalls(feed);
      } else {
        setScoreboard(null);
        setBalls([]);
      }
    } catch {
      setSelectedInnings(null);
      setScoreboard(null);
      setBalls([]);
    }
  }, []);

  useEffect(() => {
    getHealth()
      .then(() => setHealth("online"))
      .catch(() => setHealth("offline"));
    void loadMatches();
  }, [loadMatches]);

  useEffect(() => {
    if (selectedMatch) void loadMatchData(selectedMatch);
  }, [selectedMatch, loadMatchData]);

  useEffect(() => {
    if (!selectedMatch) return;

    const match = selectedMatch;
    const base = import.meta.env.VITE_WS_BASE_URL || "ws://localhost:8080";

    const socket = new WebSocket(`${base}/ws?matchId=${match.id}&since=0`);

    socket.onopen = () => {
      console.log("Krikbuzz WebSocket connected");
    };

    socket.onmessage = (event) => {
      try {
        const payload = JSON.parse(event.data) as Record<string, unknown>;

        if (payload.type === "BALL_UPDATE" || payload.type === "BALL_REPLAY") {
          const eventInningsId = Number(payload.inningsId);

          if (eventInningsId === selectedInningsIdRef.current) {
            void getScoreboard(eventInningsId)
              .then(setScoreboard)
              .catch(console.error);
            void getBalls(eventInningsId).then(setBalls).catch(console.error);
          }
        }
      } catch {
        console.error("Invalid WebSocket message");
      }
    };

    socket.onerror = (error) => {
      console.error("Krikbuzz WebSocket error:", error);
    };

    socket.onclose = (event) => {
      console.log("Krikbuzz WebSocket closed:", event.code, event.reason);
    };

    return () => socket.close();
  }, [selectedMatch?.id]);

  const isLive =
    selectedMatch?.status?.toUpperCase() === "LIVE" ||
    selectedMatch?.status?.toUpperCase() === "IN_PROGRESS";

  async function handleAuth(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setAuthBusy(true);
    setAuthError("");
    try {
      const result = await authenticate(authMode, email.trim(), password);
      localStorage.setItem("krikbuzz_token", result.accessToken);
      const nextUser = { email: result.email, role: result.role };
      localStorage.setItem("krikbuzz_user", JSON.stringify(nextUser));
      setUser(nextUser);
      setAuthOpen(false);
      setPassword("");
    } catch {
      setAuthError(
        "Unable to authenticate. Check your details and ensure the backend is running.",
      );
    } finally {
      setAuthBusy(false);
    }
  }

  function logout() {
    localStorage.removeItem("krikbuzz_token");
    localStorage.removeItem("krikbuzz_user");
    setUser(null);
  }
  async function refresh() {
    setRefreshing(true);
    if (selectedMatch) await loadMatchData(selectedMatch);
    await loadMatches();
    setRefreshing(false);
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
            <button
              className="rounded-xl border border-white/10 p-2 text-slate-300 lg:hidden"
              onClick={() => setMobileNav(!mobileNav)}
              aria-label="Toggle navigation"
            >
              <Menu size={19} />
            </button>
            <a href="/" className="flex items-center gap-2.5">
              <span className="grid h-10 w-10 place-items-center rounded-2xl bg-lime-300 text-slate-950 shadow-lg shadow-lime-300/20">
                <Activity size={22} strokeWidth={2.8} />
              </span>
              <span className="text-[19px] font-black tracking-[-0.06em]">
                KRIK<span className="text-lime-300">BUZZ</span>
                <span className="ml-1.5 align-top text-[9px] font-extrabold tracking-[0.22em] text-slate-500">
                  LIVE
                </span>
              </span>
            </a>
          </div>

          <nav className="hidden items-center gap-8 text-[13px] font-semibold text-slate-400 lg:flex">
            <a className="text-lime-300" href="#matches">
              Match centre
            </a>
            <a className="transition hover:text-white" href="#predictions">
              Predictions
            </a>
            <a className="transition hover:text-white" href="#fan-zone">
              Fan zone
            </a>
          </nav>

          <div className="flex items-center gap-3">
            <div className="hidden items-center gap-2 rounded-full border border-white/[0.08] bg-white/[0.03] px-3 py-2 text-[11px] font-semibold text-slate-400 sm:flex">
              <span
                className={`h-1.5 w-1.5 rounded-full ${health === "online" ? "bg-lime-300 shadow-[0_0_10px_#bef264]" : health === "offline" ? "bg-rose-400" : "bg-amber-300"}`}
              />
              API {health}
            </div>
            {user ? (
              <div className="flex items-center gap-2">
                <span className="hidden max-w-36 truncate text-xs text-slate-300 sm:block">
                  {user.email}
                </span>
                <span className="rounded-lg border border-lime-300/20 bg-lime-300/10 px-2 py-1 text-[10px] font-black tracking-wider text-lime-200">
                  {user.role}
                </span>
                <button
                  onClick={logout}
                  className="rounded-xl border border-white/10 p-2 text-slate-300 transition hover:bg-white/10"
                  aria-label="Sign out"
                >
                  <LogOut size={16} />
                </button>
              </div>
            ) : (
              <button
                onClick={() => {
                  setAuthMode("login");
                  setAuthOpen(true);
                }}
                className="flex items-center gap-2 rounded-xl bg-lime-300 px-4 py-2.5 text-xs font-black text-slate-950 transition hover:bg-lime-200"
              >
                <LogIn size={15} /> Sign in
              </button>
            )}
          </div>
        </div>
        {mobileNav && (
          <div className="border-t border-white/10 px-5 py-4 text-sm text-slate-300 lg:hidden">
            <div className="flex gap-6">
              <a href="#matches" onClick={() => setMobileNav(false)}>
                Match centre
              </a>
              <a href="#predictions" onClick={() => setMobileNav(false)}>
                Predictions
              </a>
              <a href="#fan-zone" onClick={() => setMobileNav(false)}>
                Fan zone
              </a>
            </div>
          </div>
        )}
      </header>

      <main className="relative mx-auto max-w-[1440px] px-4 pb-16 pt-8 sm:px-6 lg:px-8">
        <section className="mb-8 flex flex-col justify-between gap-5 md:flex-row md:items-end">
          <div>
            <div className="mb-3 flex items-center gap-2 text-[10px] font-black uppercase tracking-[0.28em] text-lime-300">
              <span className="h-px w-7 bg-lime-300" /> The pulse of every
              innings
            </div>
            <h1 className="max-w-3xl text-3xl font-black leading-[1.08] tracking-[-0.055em] sm:text-5xl">
              Cricket, closer to{" "}
              <span className="text-lime-300">every moment.</span>
            </h1>
            <p className="mt-3 max-w-2xl text-sm leading-6 text-slate-400">
              Live scores, ball-by-ball action and fan predictions — all moving
              with the match.
            </p>
          </div>
          <button
            onClick={() => void refresh()}
            className="inline-flex items-center justify-center gap-2 self-start rounded-xl border border-white/10 bg-white/[0.04] px-4 py-3 text-xs font-bold text-slate-300 transition hover:bg-white/[0.08] md:self-auto"
          >
            <Activity size={15} className={refreshing ? "animate-spin" : ""} />{" "}
            Refresh match data
          </button>
        </section>

        <section
          id="matches"
          className="grid gap-5 xl:grid-cols-[minmax(0,1.7fr)_minmax(300px,0.8fr)]"
        >
          <div className="overflow-hidden rounded-[28px] border border-white/[0.09] bg-[#101827]/90 shadow-2xl shadow-black/20">
            <div className="flex flex-wrap items-center justify-between gap-3 border-b border-white/[0.07] px-5 py-4 sm:px-7">
              <div className="flex items-center gap-2">
                <Radio size={16} className="text-lime-300" />
                <span className="text-xs font-black uppercase tracking-[0.2em] text-slate-300">
                  Match centre
                </span>
              </div>
              <span className="rounded-full border border-white/10 px-3 py-1 text-[10px] font-bold text-slate-500">
                {matches.length} MATCHES
              </span>
            </div>

            <Scoreboard
              match={selectedMatch}
              innings={selectedInnings}
              scoreboard={scoreboard}
              isLive={Boolean(isLive)}
            />
          </div>

          <aside className="flex flex-col gap-4">
            <div className="rounded-[24px] border border-white/[0.09] bg-[#101827]/90 p-5">
              <div className="mb-4 flex items-center justify-between">
                <h3 className="text-xs font-black uppercase tracking-[0.18em] text-slate-300">
                  Your fixtures
                </h3>
                <Clock3 size={16} className="text-slate-500" />
              </div>
              <div className="space-y-2">
                {matches.slice(0, 5).map((match) => (
                  <button
                    key={match.id}
                    onClick={() => setSelectedMatch(match)}
                    className={`w-full rounded-xl border p-3 text-left transition ${selectedMatch?.id === match.id ? "border-lime-300/30 bg-lime-300/[0.07]" : "border-white/[0.06] bg-white/[0.02] hover:bg-white/[0.05]"}`}
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="truncate text-xs font-bold text-slate-200">
                        {match.team1} <span className="text-slate-600">vs</span>{" "}
                        {match.team2}
                      </span>
                      <span className="text-[9px] font-black uppercase text-slate-500">
                        {match.status}
                      </span>
                    </div>
                    <p className="mt-1 text-[10px] text-slate-500">
                      {formatDate(match.startTime)} · {match.matchType}
                    </p>
                  </button>
                ))}
                {!matches.length && (
                  <p className="rounded-xl border border-dashed border-white/10 p-4 text-xs leading-5 text-slate-500">
                    Your match list will appear here once the API has match
                    records.
                  </p>
                )}
              </div>
            </div>
            <div className="rounded-[24px] border border-lime-300/15 bg-gradient-to-br from-lime-300/[0.09] to-transparent p-5">
              <div className="flex items-center gap-2 text-lime-200">
                <Sparkles size={16} />
                <h3 className="text-xs font-black uppercase tracking-[0.18em]">
                  Fan advantage
                </h3>
              </div>
              <p className="mt-3 text-sm font-semibold leading-6 text-slate-200">
                Read the game. Call the over. Own the leaderboard.
              </p>
              <p className="mt-2 text-xs leading-5 text-slate-500">
                Make your over prediction before the first delivery locks it in.
              </p>
              <a
                href="#predictions"
                className="mt-4 inline-flex items-center gap-2 text-xs font-black text-lime-300"
              >
                Make a prediction <ArrowRight size={14} />
              </a>
            </div>
          </aside>
        </section>
        {user?.role === "ADMIN" && (
          <ScoringPanel
            match={selectedMatch}
            innings={selectedInnings}
            onRecorded={() =>
              selectedMatch ? loadMatchData(selectedMatch) : Promise.resolve()
            }
          />
        )}

        <section className="mt-6 grid gap-5 lg:grid-cols-[1.25fr_0.75fr]">
          <BallFeed balls={balls} />

          <PredictionPanel
            innings={selectedInnings}
            userRole={user?.role ?? null}
            onSignIn={() => {
              setAuthMode("login");
              setAuthOpen(true);
            }}
          />
        </section>

        <section id="fan-zone" className="mt-6 grid gap-4 md:grid-cols-3">
          <div className="md:col-span-1">
            <PredictionLeaderboard matchId={1} />
          </div>
          <InfoCard
            icon={<MessageCircle size={17} />}
            title="Fan zone chat"
            description="A shared match conversation with moderation is coming next."
            tag="Backend in progress"
          />
          <InfoCard
            icon={<Sparkles size={17} />}
            title="Ask the match"
            description="Get context-aware answers from the live match data."
            tag="AI feature planned"
          />
        </section>
        <section className="mt-6">
  <FanZoneChat
    matchId={selectedMatch?.id ?? null}
    token={localStorage.getItem('krikbuzz_token')}
    role={user?.role ?? null}
  />
</section>


        <footer className="mt-12 flex flex-col justify-between gap-3 border-t border-white/[0.07] pt-6 text-[10px] font-semibold uppercase tracking-[0.16em] text-slate-600 sm:flex-row">
          <span>Krikbuzz Live · Every ball tells a story</span>
          <span>Built for the fans · Powered by live data</span>
        </footer>
      </main>

      {authOpen && (
        <div
          className="fixed inset-0 z-50 grid place-items-center bg-black/70 p-4 backdrop-blur-sm"
          onClick={() => setAuthOpen(false)}
        >
          <div
            className="w-full max-w-md rounded-[28px] border border-white/10 bg-[#111a29] p-6 shadow-2xl"
            onClick={(event) => event.stopPropagation()}
          >
            <div className="mb-6 flex items-start justify-between">
              <div>
                <p className="text-[10px] font-black uppercase tracking-[0.2em] text-lime-300">
                  Welcome to the fan zone
                </p>
                <h2 className="mt-2 text-2xl font-black">
                  {authMode === "login" ? "Sign in" : "Create your account"}
                </h2>
              </div>
              <button
                onClick={() => setAuthOpen(false)}
                className="rounded-xl p-2 text-slate-400 hover:bg-white/5"
                aria-label="Close"
              >
                <X size={18} />
              </button>
            </div>
            <form
              onSubmit={(event) => void handleAuth(event)}
              className="space-y-4"
            >
              <div>
                <label
                  htmlFor="email"
                  className="mb-2 block text-xs font-bold text-slate-400"
                >
                  Email
                </label>
                <input
                  id="email"
                  type="email"
                  required
                  value={email}
                  onChange={(event) => setEmail(event.target.value)}
                  className="w-full rounded-xl border border-white/10 bg-black/20 px-4 py-3 text-sm outline-none focus:border-lime-300/50"
                  placeholder="you@example.com"
                />
              </div>
              <div>
                <label
                  htmlFor="password"
                  className="mb-2 block text-xs font-bold text-slate-400"
                >
                  Password
                </label>
                <input
                  id="password"
                  type="password"
                  minLength={8}
                  required
                  value={password}
                  onChange={(event) => setPassword(event.target.value)}
                  className="w-full rounded-xl border border-white/10 bg-black/20 px-4 py-3 text-sm outline-none focus:border-lime-300/50"
                  placeholder="At least 8 characters"
                />
              </div>
              {authError && (
                <p
                  role="alert"
                  className="rounded-xl bg-rose-400/10 p-3 text-xs text-rose-300"
                >
                  {authError}
                </p>
              )}
              <button
                disabled={authBusy}
                className="w-full rounded-xl bg-lime-300 py-3 text-sm font-black text-slate-950 transition hover:bg-lime-200 disabled:opacity-50"
              >
                {authBusy
                  ? "Please wait…"
                  : authMode === "login"
                    ? "Sign in securely"
                    : "Create FAN account"}
              </button>
            </form>
            <p className="mt-5 text-center text-xs text-slate-500">
              {authMode === "login"
                ? "New to Krikbuzz?"
                : "Already registered?"}{" "}
              <button
                onClick={() => {
                  setAuthMode(authMode === "login" ? "register" : "login");
                  setAuthError("");
                }}
                className="font-bold text-lime-300"
              >
                {authMode === "login" ? "Create account" : "Sign in"}
              </button>
            </p>
          </div>
        </div>
      )}
    </div>
  );
}

export default App;
