
import { useEffect, useState } from "react"
import { Trophy, Medal, RefreshCw } from "lucide-react"
import {
  getPredictionLeaderboard,
  type LeaderboardEntry,
} from "../../services/api"

interface Props {
  matchId: number
}

export default function PredictionLeaderboard({ matchId }: Props) {
  const [entries, setEntries] = useState<LeaderboardEntry[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState("")

  async function loadLeaderboard() {
    try {
      setError("")
      const data = await getPredictionLeaderboard(matchId)
      setEntries(data)
    } catch {
      setError("Unable to load leaderboard.")
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    setLoading(true)
    loadLeaderboard()

    const interval = window.setInterval(loadLeaderboard, 10000)

    return () => window.clearInterval(interval)
  }, [matchId])

  return (
    <section className="rounded-2xl border border-white/10 bg-slate-900 p-5">
      <div className="mb-5 flex items-center justify-between">
        <div className="flex items-center gap-3">
          <div className="rounded-xl bg-amber-400/10 p-2">
            <Trophy className="h-5 w-5 text-amber-400" />
          </div>

          <div>
            <h2 className="text-lg font-bold text-white">
              Prediction leaderboard
            </h2>
            <p className="text-xs text-slate-400">
              Compete with other cricket fans
            </p>
          </div>
        </div>

        <button
          onClick={loadLeaderboard}
          className="rounded-lg p-2 text-slate-400 hover:bg-white/10 hover:text-white"
          aria-label="Refresh leaderboard"
        >
          <RefreshCw className="h-4 w-4" />
        </button>
      </div>

      {loading ? (
        <p className="py-8 text-center text-sm text-slate-400">
          Loading leaderboard...
        </p>
      ) : error ? (
        <p className="py-8 text-center text-sm text-red-400">
          {error}
        </p>
      ) : entries.length === 0 ? (
        <div className="py-8 text-center">
          <Trophy className="mx-auto mb-3 h-8 w-8 text-slate-600" />
          <p className="font-medium text-slate-300">
            No scores yet
          </p>
          <p className="mt-1 text-sm text-slate-500">
            Complete an over to earn prediction points.
          </p>
        </div>
      ) : (
        <div className="space-y-3">
          {entries.map((entry) => (
            <div
              key={entry.fanId}
              className="flex items-center justify-between rounded-xl border border-white/5 bg-slate-800/70 p-3"
            >
              <div className="flex items-center gap-3">
                <div className="flex h-9 w-9 items-center justify-center rounded-full bg-slate-700 text-sm font-bold text-white">
                  {entry.rank <= 3 ? (
                    <Medal
                      className={`h-5 w-5 ${
                        entry.rank === 1
                          ? "text-amber-400"
                          : entry.rank === 2
                            ? "text-slate-300"
                            : "text-orange-400"
                      }`}
                    />
                  ) : (
                    entry.rank
                  )}
                </div>

                <div>
                  <p className="text-sm font-semibold text-white">
                    {entry.fanEmail.split("@")[0]}
                  </p>
                  <p className="text-xs text-slate-500">
                    Rank #{entry.rank}
                  </p>
                </div>
              </div>

              <div className="text-right">
                <p className="text-lg font-bold text-amber-400">
                  {entry.totalPoints}
                </p>
                <p className="text-xs text-slate-500">points</p>
              </div>
            </div>
          ))}
        </div>
      )}
    </section>
  )
}
