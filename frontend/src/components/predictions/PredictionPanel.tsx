
import { useState } from 'react'
import { ArrowUpRight, Target } from 'lucide-react'
import { errorText, submitPrediction, type OpenOver } from '../../services/api'

type PredictionPanelProps = {
  openOver: OpenOver | null
  userRole: 'ADMIN' | 'FAN' | null
  onSignIn: () => void
}

export default function PredictionPanel({
  openOver,
  userRole,
  onSignIn,
}: PredictionPanelProps) {
  const [predictionMessage, setPredictionMessage] = useState('')

  async function handlePrediction(bucket: string) {
    if (!openOver) return

    setPredictionMessage('')

    try {
      await submitPrediction(openOver, bucket)
      setPredictionMessage(`Locked in ${bucket} runs for over ${openOver.over}.`)
    } catch (error) {
      setPredictionMessage(errorText(error, 'Could not submit your prediction.'))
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
        One prediction per fan, per over. Predictions lock on the first delivery. 10 points for the right range, 3 for a neighbouring one.
      </p>

      <p className="mb-2 mt-6 text-[11px] font-bold text-slate-400">
        {openOver ? `Runs in over ${openOver.over} (innings ${openOver.innings})` : 'Predicted runs'}
      </p>

      <div className="grid grid-cols-3 gap-2">
        {['0-5', '6-10', '11+'].map((bucket) => (
          <button
            key={bucket}
            type="button"
            onClick={() => void handlePrediction(bucket)}
            disabled={!openOver || userRole !== 'FAN'}
            className="rounded-xl bg-lime-300 px-4 py-3 text-sm font-black text-slate-950 transition hover:bg-lime-200 disabled:cursor-not-allowed disabled:opacity-40"
          >
            {bucket}
          </button>
        ))}
      </div>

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

    </div>
  )
}