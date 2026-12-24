
import { CircleDot } from 'lucide-react'
import type { Match, Innings, Scoreboard as ScoreboardData } from '../../services/api'

type ScoreboardProps = {
  match: Match | null
  innings: Innings | null
  scoreboard: ScoreboardData | null
  isLive: boolean
}

const initials = (team: string) =>
  team.split(/\s+/).map((part) => part[0]).join('').slice(0, 3).toUpperCase()

function Metric({
  label,
  value,
  small = false,
}: {
  label: string
  value: string
  small?: boolean
}) {
  return (
    <div className="px-2">
      <p className="text-[9px] font-bold uppercase tracking-[0.16em] text-slate-500">
        {label}
      </p>
      <p className={`mt-1 truncate font-black text-slate-100 ${small ? 'text-xs' : 'text-lg'}`}>
        {value}
      </p>
    </div>
  )
}

export default function Scoreboard({
  match,
  innings,
  scoreboard,
  isLive,
}: ScoreboardProps) {
  if (!match) {
    return (
      <div className="p-10 text-center">
        <div className="mx-auto grid h-14 w-14 place-items-center rounded-2xl bg-white/5 text-slate-500">
          <CircleDot />
        </div>
        <h2 className="mt-4 text-lg font-bold">No matches found</h2>
        <p className="mt-2 text-sm text-slate-500">
          Create a match from the backend admin tools to see it here.
        </p>
      </div>
    )
  }

  return (
    <div className="p-5 sm:p-8">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-2">
          <span className={`flex items-center gap-2 rounded-full px-3 py-1.5 text-[10px] font-black tracking-widest ${isLive ? 'bg-rose-500/10 text-rose-300' : 'bg-white/[0.06] text-slate-400'}`}>
            {isLive && <span className="h-1.5 w-1.5 animate-pulse rounded-full bg-rose-400" />}
            {match.status}
          </span>
          <span className="text-[10px] font-bold uppercase tracking-wider text-slate-500">
            {match.matchType}
          </span>
        </div>
        <span className="text-xs text-slate-500">{match.venue}</span>
      </div>

      <div className="mt-9 grid grid-cols-[1fr_auto_1fr] items-center gap-3 sm:gap-8">
        <div className="min-w-0 text-center">
          <div className="mx-auto mb-3 grid h-16 w-16 place-items-center rounded-[22px] border border-blue-300/20 bg-blue-400/10 text-lg font-black text-blue-100 sm:h-20 sm:w-20 sm:text-xl">
            {initials(match.team1)}
          </div>
          <h2 className="truncate text-base font-extrabold sm:text-xl">
            {match.team1}
          </h2>
          {scoreboard?.battingTeam === match.team1 && (
            <p className="mt-2 text-2xl font-black tracking-tight sm:text-3xl">
              {scoreboard.totalRuns}/{scoreboard.wickets}
              <span className="ml-2 text-xs font-semibold text-slate-500">
                ({scoreboard.overs})
              </span>
            </p>
          )}
        </div>

        <div className="text-center">
          <span className="text-[10px] font-black tracking-[0.3em] text-slate-600">
            VS
          </span>
          <div className="mx-auto my-3 h-px w-10 bg-white/10" />
          <span className="text-[10px] font-bold text-lime-300">
            {innings ? `INNINGS ${innings.inningsNumber}` : 'MATCH'}
          </span>
        </div>

        <div className="min-w-0 text-center">
          <div className="mx-auto mb-3 grid h-16 w-16 place-items-center rounded-[22px] border border-emerald-300/20 bg-emerald-400/10 text-lg font-black text-emerald-100 sm:h-20 sm:w-20 sm:text-xl">
            {initials(match.team2)}
          </div>
          <h2 className="truncate text-base font-extrabold sm:text-xl">
            {match.team2}
          </h2>
          {scoreboard?.battingTeam === match.team2 && (
            <p className="mt-2 text-2xl font-black tracking-tight sm:text-3xl">
              {scoreboard.totalRuns}/{scoreboard.wickets}
              <span className="ml-2 text-xs font-semibold text-slate-500">
                ({scoreboard.overs})
              </span>
            </p>
          )}
        </div>
      </div>

      <div className="mt-8 grid grid-cols-3 divide-x divide-white/[0.07] rounded-2xl border border-white/[0.07] bg-black/20 py-4 text-center">
        <Metric label="Run rate" value={scoreboard ? scoreboard.runRate.toFixed(2) : '—'} />
        <Metric label="Legal balls" value={scoreboard ? String(scoreboard.legalBalls) : '—'} />
        <Metric label="Venue" value={match.venue || 'TBC'} small />
      </div>

      {scoreboard && (
        <div className="mt-4 flex items-center justify-between text-xs text-slate-500">
          <span>{scoreboard.battingTeam} batting</span>
          <span>{scoreboard.totalRuns} runs · {scoreboard.wickets} wickets</span>
        </div>
      )}
    </div>
  )
}
