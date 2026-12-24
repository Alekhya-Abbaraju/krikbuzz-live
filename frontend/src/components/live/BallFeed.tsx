
import { Wifi } from 'lucide-react'
import type { Ball } from '../../services/api'

type BallFeedProps = {
  balls: Ball[]
}

export default function BallFeed({ balls }: BallFeedProps) {
  const latestBalls = [...balls].reverse().slice(0, 8)

  return (
    <div className="rounded-[26px] border border-white/[0.09] bg-[#101827]/90 p-5 sm:p-7">
      <div className="mb-5 flex items-center justify-between">
        <div>
          <p className="text-[10px] font-black uppercase tracking-[0.2em] text-lime-300">
            Live feed
          </p>
          <h2 className="mt-1 text-lg font-extrabold">
            Ball-by-ball action
          </h2>
        </div>

        <span className="flex items-center gap-1.5 text-[10px] font-bold text-emerald-300">
          <Wifi size={13} /> REALTIME
        </span>
      </div>

      {latestBalls.length ? (
        <div className="space-y-2">
          {latestBalls.map((ball) => (
            <div
              key={ball.id}
              className="flex items-center gap-3 rounded-xl border border-white/[0.06] bg-black/15 px-3 py-3"
            >
              <div
                className={`grid h-10 w-10 shrink-0 place-items-center rounded-xl text-sm font-black ${
                  ball.wicket
                    ? 'bg-rose-400/10 text-rose-300'
                    : ball.runs + ball.extraRuns >= 4
                      ? 'bg-lime-300/10 text-lime-200'
                      : 'bg-white/[0.06] text-slate-200'
                }`}
              >
                {ball.wicket ? 'W' : ball.runs + ball.extraRuns}
              </div>

              <div className="min-w-0 flex-1">
                <p className="truncate text-xs font-bold text-slate-200">
                  {ball.batter}{' '}
                  <span className="font-normal text-slate-500">
                    vs {ball.bowler}
                  </span>
                </p>
                <p className="mt-1 truncate text-[10px] text-slate-500">
                  {ball.commentary ||
                    (ball.wicket ? 'Wicket!' : 'Delivery recorded')}
                </p>
              </div>

              <span className="shrink-0 text-[10px] font-bold text-slate-500">
                {ball.overNumber}.{ball.ballInOver}
              </span>
            </div>
          ))}
        </div>
      ) : (
        <div className="rounded-2xl border border-dashed border-white/10 p-8 text-center text-xs text-slate-500">
          Ball updates will appear here as the innings progresses.
        </div>
      )}
    </div>
  )
}
