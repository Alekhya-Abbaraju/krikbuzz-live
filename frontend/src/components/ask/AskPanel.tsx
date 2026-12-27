import { useState, type FormEvent } from 'react'
import { Sparkles } from 'lucide-react'
import { askMatch, errorText } from '../../services/api'

export default function AskPanel({ signedIn }: { signedIn: boolean }) {
  const [question, setQuestion] = useState('')
  const [answer, setAnswer] = useState('')
  const [busy, setBusy] = useState(false)

  async function ask(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setBusy(true)
    try {
      setAnswer(await askMatch(question))
    } catch (error) {
      setAnswer(errorText(error, 'Could not get an answer. Please try again.'))
    } finally {
      setBusy(false)
    }
  }

  return (
    <section className="rounded-2xl border border-white/10 bg-slate-900 p-5">
      <div className="flex items-center gap-2 text-lime-300">
        <Sparkles size={17} />
        <h2 className="text-lg font-bold text-white">Ask the match</h2>
      </div>
      <p className="mt-1 text-xs text-slate-400">Answers come only from this match's data.</p>
      <form onSubmit={(event) => void ask(event)} className="mt-4 flex gap-2">
        <input
          aria-label="Question about the match"
          value={question}
          onChange={(event) => setQuestion(event.target.value)}
          maxLength={300}
          required
          disabled={!signedIn}
          placeholder={signedIn ? 'Who is the top scorer?' : 'Sign in to ask'}
          className="min-w-0 flex-1 rounded-xl border border-white/10 bg-black/20 px-4 py-3 text-sm text-white outline-none focus:border-lime-300/50 disabled:opacity-50"
        />
        <button
          disabled={!signedIn || busy}
          className="rounded-xl bg-lime-300 px-4 text-xs font-black text-slate-950 disabled:opacity-40"
        >
          {busy ? 'Asking…' : 'Ask'}
        </button>
      </form>
      <p aria-live="polite" className="mt-4 text-sm text-slate-200">{answer}</p>
    </section>
  )
}
