
import { useState } from 'react'
import { ArrowUpRight, Target } from 'lucide-react'
import { submitPrediction } from '../../services/api'
import type { Innings } from '../../services/api'

type PredictionPanelProps = {
  innings: Innings | null
  userRole: 'ADMIN' | 'FAN' | null
  onSignIn: () => void
}

export default function PredictionPanel({
  innings,
  userRole,
  onSignIn,
}: PredictionPanelProps) {
  const [prediction, setPrediction] = useState('12')
  const [predictionMessage, setPredictionMessage] = useState('')

  async function handlePrediction(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!innings) return

    setPredictionMessage('')

    try {
      await submitPrediction(innings.id, Number(prediction))
      setPredictionMessage(
        'Prediction submitted! It will lock when the over begins.',
      )
    } catch {
      setPredictionMessage(
        'Could not submit. Sign in as a FAN and check whether this over has already started.',
      )
    }
  }

  return (
    <div
      id="predictions"
      className="rounded-[26px] border border-white/[0.09] bg-[#101827]/90 p-5 sm:p-7"
    >
      <div className="flex items-center gap-2 text-lime-300">
        <Target size={17} />
        <span className="text-[10px] font-black uppercase tracking-[0.2em]">
          Over predictor
        </span>
      </div>

      <h2 className="mt-3 text-xl font-extrabold">Call the next over.</h2>

      <p className="mt-2 text-xs leading-5 text-slate-500">
        One prediction per fan, per over. Predictions lock on the first delivery.
      </p>

      <form onSubmit={(event) => void handlePrediction(event)} className="mt-6">
        <label
          htmlFor="predictedRuns"
          className="mb-2 block text-[11px] font-bold text-slate-400"
        >
          Predicted total runs
        </label>

        <div className="flex gap-2">
          <input
            id="predictedRuns"
            type="number"
            min="0"
            max="100"
            value={prediction}
            onChange={(event) => setPrediction(event.target.value)}
            className="min-w-0 flex-1 rounded-xl border border-white/10 bg-black/20 px-4 py-3 text-lg font-black text-white outline-none transition focus:border-lime-300/50"
          />

          <button
            type="submit"
            disabled={!innings || !userRole || userRole !== 'FAN'}
            className="rounded-xl bg-lime-300 px-4 py-3 text-xs font-black text-slate-950 transition hover:bg-lime-200 disabled:cursor-not-allowed disabled:opacity-40"
          >
            Predict
          </button>
        </div>
      </form>

      {!userRole && (
        <button
          onClick={onSignIn}
          className="mt-3 text-[11px] font-bold text-lime-300 hover:text-lime-200"
        >
          Sign in as a fan to predict{' '}
          <ArrowUpRight size={12} className="inline" />
        </button>
      )}

      {userRole === 'ADMIN' && (
        <p className="mt-3 text-[11px] text-amber-300">
          Admin accounts cannot submit fan predictions.
        </p>
      )}

      {predictionMessage && (
        <p className="mt-3 rounded-xl bg-white/[0.05] p-3 text-xs leading-5 text-slate-300">
          {predictionMessage}
        </p>
      )}

      {!innings && (
        <p className="mt-3 text-[11px] text-slate-500">
          Select a match with an innings to enable predictions.
        </p>
      )}
    </div>
  )
}