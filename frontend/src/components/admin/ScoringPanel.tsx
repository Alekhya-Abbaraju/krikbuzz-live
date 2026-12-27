import { useState } from 'react'
import { Activity } from 'lucide-react'
import { bowlNextBall, errorText } from '../../services/api'

export default function ScoringPanel() {
  const [message, setMessage] = useState('')
  const [busy, setBusy] = useState(false)

  async function bowl() {
    setBusy(true)
    try {
      await bowlNextBall()
      setMessage('Delivery recorded successfully!')
    } catch (error) {
      setMessage(errorText(error, 'Could not record delivery. Check your ADMIN access.'))
    } finally {
      setBusy(false)
    }
  }

  return (
    <section className="mt-6 rounded-[26px] border border-lime-300/20 bg-[#101827]/95 p-5 shadow-xl sm:p-7">
      <div className="flex items-center gap-2 text-lime-300">
        <Activity size={17} />
        <span className="text-[10px] font-black uppercase tracking-[0.2em]">Admin control</span>
      </div>
      <h2 className="mt-2 text-xl font-extrabold">Simulator</h2>
      <p className="mt-1 text-xs text-slate-500">The demo match runs by itself. You can also bowl the next ball now.</p>
      <button
        onClick={() => void bowl()}
        disabled={busy}
        className="mt-4 rounded-xl bg-lime-300 px-5 py-3.5 text-sm font-black text-slate-950 transition hover:bg-lime-200 disabled:opacity-50"
      >
        Bowl next ball
      </button>
      {message && <p role="status" className="mt-3 rounded-xl bg-white/[0.05] p-3 text-xs text-slate-300">{message}</p>}
    </section>
  )
}
