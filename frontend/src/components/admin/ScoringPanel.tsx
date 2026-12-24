
import { useState } from 'react'
import type { FormEvent } from 'react'
import { Activity } from 'lucide-react'
import {
  recordBall,
  type Innings,
  type Match,
  type RecordBallRequest,
} from '../../services/api'

type ScoringPanelProps = {
  match: Match | null
  innings: Innings | null
  onRecorded: () => Promise<void>
}

export default function ScoringPanel({
  match,
  innings,
  onRecorded,
}: ScoringPanelProps) {
  const [batter, setBatter] = useState('Steve Smith')
  const [bowler, setBowler] = useState('Jasprit Bumrah')
  const [runs, setRuns] = useState('0')
  const [extraType, setExtraType] = useState('')
  const [extraRuns, setExtraRuns] = useState('0')
  const [wicket, setWicket] = useState(false)
  const [wicketType, setWicketType] = useState('')
  const [dismissedBatter, setDismissedBatter] = useState('')
  const [commentary, setCommentary] = useState('')
  const [scoringMessage, setScoringMessage] = useState('')
  const [scoringBusy, setScoringBusy] = useState(false)

  async function handleRecordBall(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()

    if (!innings || !match) return

    const runsValue = Number(runs)
    const extraRunsValue = Number(extraRuns)

    if (!batter.trim() || !bowler.trim()) {
      setScoringMessage('Enter both batter and bowler names.')
      return
    }

    if (!Number.isInteger(runsValue) || runsValue < 0 || runsValue > 6) {
      setScoringMessage('Runs must be between 0 and 6.')
      return
    }

    if (!Number.isInteger(extraRunsValue) || extraRunsValue < 0) {
      setScoringMessage('Extra runs cannot be negative.')
      return
    }

    if (
      (extraType === 'WIDE' || extraType === 'NO_BALL') &&
      extraRunsValue < 1
    ) {
      setScoringMessage(
        'Wide and no-ball deliveries require at least 1 extra run.',
      )
      return
    }

    if (wicket && (!wicketType || !dismissedBatter.trim())) {
      setScoringMessage(
        'Select a wicket type and enter the dismissed batter.',
      )
      return
    }

    const payload: RecordBallRequest = {
      batter: batter.trim(),
      bowler: bowler.trim(),
      runs: runsValue,
      extraRuns: extraRunsValue,
      extraType: extraType
        ? extraType as RecordBallRequest['extraType']
        : null,
      wicket,
      wicketType: wicket ? wicketType : null,
      dismissedBatter: wicket ? dismissedBatter.trim() : null,
      legalDelivery: extraType !== 'WIDE' && extraType !== 'NO_BALL',
      commentary: commentary.trim() || null,
    }

    setScoringBusy(true)
    setScoringMessage('')

    try {
      await recordBall(innings.id, payload)
      await onRecorded()

      setScoringMessage('Delivery recorded successfully!')
      setRuns('0')
      setExtraType('')
      setExtraRuns('0')
      setWicket(false)
      setWicketType('')
      setDismissedBatter('')
      setCommentary('')
    } catch (error) {
      console.error('Failed to record delivery:', error)
      setScoringMessage(
        'Could not record delivery. Check your ADMIN access and backend response.',
      )
    } finally {
      setScoringBusy(false)
    }
  }

  return (
    <section className="mt-6 rounded-[26px] border border-lime-300/20 bg-[#101827]/95 p-5 shadow-xl sm:p-7">
      <div className="mb-6 flex items-center justify-between">
        <div>
          <div className="flex items-center gap-2 text-lime-300">
            <Activity size={17} />
            <span className="text-[10px] font-black uppercase tracking-[0.2em]">
              Admin control
            </span>
          </div>

          <h2 className="mt-2 text-xl font-extrabold">
            Record a delivery
          </h2>

          <p className="mt-1 text-xs text-slate-500">
            {match?.team1} vs {match?.team2}
            {' · '}
            {innings
              ? `Innings ${innings.inningsNumber} · ${innings.battingTeam} batting`
              : 'No innings available'}
          </p>
        </div>

        <span className="rounded-lg border border-lime-300/20 bg-lime-300/10 px-3 py-1.5 text-[10px] font-black text-lime-200">
          ADMIN
        </span>
      </div>

      {!innings ? (
        <p className="rounded-xl bg-amber-300/10 p-4 text-sm text-amber-200">
          Create an innings before recording deliveries.
        </p>
      ) : (
        <form
          onSubmit={(event) => void handleRecordBall(event)}
          className="space-y-5"
        >
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label htmlFor="batter" className="mb-2 block text-xs font-bold text-slate-400">
                Batter
              </label>
              <input
                id="batter"
                required
                value={batter}
                onChange={(event) => setBatter(event.target.value)}
                className="w-full rounded-xl border border-white/10 bg-black/20 px-4 py-3 text-sm text-white outline-none focus:border-lime-300/50"
              />
            </div>

            <div>
              <label htmlFor="bowler" className="mb-2 block text-xs font-bold text-slate-400">
                Bowler
              </label>
              <input
                id="bowler"
                required
                value={bowler}
                onChange={(event) => setBowler(event.target.value)}
                className="w-full rounded-xl border border-white/10 bg-black/20 px-4 py-3 text-sm text-white outline-none focus:border-lime-300/50"
              />
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label htmlFor="runs" className="mb-2 block text-xs font-bold text-slate-400">
                Batter runs
              </label>
              <select
                id="runs"
                value={runs}
                onChange={(event) => setRuns(event.target.value)}
                className="w-full rounded-xl border border-white/10 bg-[#0b1220] px-4 py-3 text-sm text-white outline-none focus:border-lime-300/50"
              >
                {[0, 1, 2, 3, 4, 5, 6].map((value) => (
                  <option key={value} value={value}>
                    {value} runs
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label htmlFor="extraType" className="mb-2 block text-xs font-bold text-slate-400">
                Extra type
              </label>
              <select
                id="extraType"
                value={extraType}
                onChange={(event) => setExtraType(event.target.value)}
                className="w-full rounded-xl border border-white/10 bg-[#0b1220] px-4 py-3 text-sm text-white outline-none focus:border-lime-300/50"
              >
                <option value="">No extras</option>
                <option value="WIDE">Wide</option>
                <option value="NO_BALL">No ball</option>
                <option value="BYE">Bye</option>
                <option value="LEG_BYE">Leg bye</option>
              </select>
            </div>
          </div>

          <div>
            <label htmlFor="extraRuns" className="mb-2 block text-xs font-bold text-slate-400">
              Extra runs
            </label>
            <input
              id="extraRuns"
              type="number"
              min="0"
              value={extraRuns}
              onChange={(event) => setExtraRuns(event.target.value)}
              className="w-full rounded-xl border border-white/10 bg-black/20 px-4 py-3 text-sm text-white outline-none focus:border-lime-300/50"
            />
          </div>

          <div className="rounded-xl border border-white/10 bg-black/15 p-4">
            <label className="flex cursor-pointer items-center gap-3 text-sm font-bold text-slate-200">
              <input
                type="checkbox"
                checked={wicket}
                onChange={(event) => setWicket(event.target.checked)}
                className="h-4 w-4 accent-lime-300"
              />
              Wicket on this delivery
            </label>

            {wicket && (
              <div className="mt-4 grid gap-4 sm:grid-cols-2">
                <div>
                  <label htmlFor="wicketType" className="mb-2 block text-xs font-bold text-slate-400">
                    Wicket type
                  </label>
                  <select
                    id="wicketType"
                    required
                    value={wicketType}
                    onChange={(event) => setWicketType(event.target.value)}
                    className="w-full rounded-xl border border-white/10 bg-[#0b1220] px-4 py-3 text-sm text-white"
                  >
                    <option value="">Select wicket type</option>
                    {['BOWLED', 'CAUGHT', 'LBW', 'RUN_OUT', 'STUMPED', 'HIT_WICKET'].map((type) => (
                      <option key={type} value={type}>
                        {type.replace('_', ' ')}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label htmlFor="dismissedBatter" className="mb-2 block text-xs font-bold text-slate-400">
                    Dismissed batter
                  </label>
                  <input
                    id="dismissedBatter"
                    required
                    value={dismissedBatter}
                    onChange={(event) => setDismissedBatter(event.target.value)}
                    className="w-full rounded-xl border border-white/10 bg-black/20 px-4 py-3 text-sm text-white"
                  />
                </div>
              </div>
            )}
          </div>

          <div>
            <label htmlFor="commentary" className="mb-2 block text-xs font-bold text-slate-400">
              Commentary (optional)
            </label>
            <input
              id="commentary"
              value={commentary}
              onChange={(event) => setCommentary(event.target.value)}
              placeholder="Smith drives through the covers..."
              className="w-full rounded-xl border border-white/10 bg-black/20 px-4 py-3 text-sm text-white outline-none focus:border-lime-300/50"
            />
          </div>

          <button
            type="submit"
            disabled={scoringBusy || !innings}
            className="w-full rounded-xl bg-lime-300 px-5 py-3.5 text-sm font-black text-slate-950 transition hover:bg-lime-200 disabled:cursor-not-allowed disabled:opacity-50 sm:w-auto"
          >
            {scoringBusy ? 'Recording delivery...' : 'Record delivery'}
          </button>

          {scoringMessage && (
            <p
              role="status"
              className="rounded-xl bg-white/[0.05] p-3 text-xs text-slate-300"
            >
              {scoringMessage}
            </p>
          )}
        </form>
      )}
    </section>
  )
}
