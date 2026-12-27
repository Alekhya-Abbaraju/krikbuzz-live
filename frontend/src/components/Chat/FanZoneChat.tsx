import { useEffect, useRef, useState } from 'react'
import { MessageCircle, Send, Wifi, WifiOff } from 'lucide-react'
import { errorText, sendChat, type ChatMessage } from '../../services/api'

type Props = {
  messages: ChatMessage[]
  connected: boolean
  role: 'ADMIN' | 'FAN' | null
  ownName: string
}

export default function FanZoneChat({ messages, connected, role, ownName }: Props) {
  const [content, setContent] = useState('')
  const [error, setError] = useState('')
  const listRef = useRef<HTMLDivElement | null>(null)

  // scroll only the chat box, not the whole page
  useEffect(() => {
    listRef.current?.scrollTo({ top: listRef.current.scrollHeight, behavior: 'smooth' })
  }, [messages])

  async function sendMessage(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const trimmed = content.trim()
    if (!trimmed) return

    try {
      await sendChat(trimmed)
      setContent('')
      setError('')
    } catch (err) {
      setError(errorText(err, 'Unable to send your message'))
    }
  }

  return (
    <section className="overflow-hidden rounded-[26px] border border-white/[0.09] bg-[#101827]/90">

      <div className="flex items-center justify-between border-b border-white/[0.07] px-5 py-5 sm:px-7">

        <div className="flex items-center gap-3">
          <div className="grid h-10 w-10 place-items-center rounded-xl bg-lime-300/10 text-lime-300">
            <MessageCircle size={19} />
          </div>

          <div>
            <h2 className="text-sm font-black text-white">
              Fan Zone Chat
            </h2>

            <p className="mt-1 text-[10px] text-slate-500">
              Talk cricket with other fans
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2 text-[10px] font-bold">
          {connected ? (
            <>
              <Wifi size={14} className="text-lime-300" />
              <span className="text-lime-300">CONNECTED</span>
            </>
          ) : (
            <>
              <WifiOff size={14} className="text-slate-500" />
              <span className="text-slate-500">OFFLINE</span>
            </>
          )}
        </div>
      </div>

      {role !== 'FAN' ? (
        <div className="p-8 text-center">
          <p className="text-sm font-bold text-slate-300">
            Sign in with a FAN account to join the chat.
          </p>
        </div>
      ) : (
        <>
          <div ref={listRef} aria-live="polite" className="h-[360px] space-y-3 overflow-y-auto p-4 sm:p-6">

            {messages.length === 0 && (
              <div className="grid h-full place-items-center text-center">
                <div>
                  <MessageCircle
                    size={30}
                    className="mx-auto text-slate-600"
                  />
                  <p className="mt-3 text-sm font-bold text-slate-300">
                    No messages yet
                  </p>
                  <p className="mt-1 text-xs text-slate-500">
                    Start the conversation!
                  </p>
                </div>
              </div>
            )}

            {messages.map((message) => {
              const ownMessage = message.name === ownName

              return (
                <div
                  key={message.id}
                  className={`flex ${ownMessage ? 'justify-end' : 'justify-start'}`}
                >
                  <div
                    className={`max-w-[85%] rounded-2xl px-4 py-3 ${
                      ownMessage
                        ? 'rounded-br-sm bg-lime-300 text-slate-950'
                        : 'rounded-bl-sm border border-white/[0.07] bg-white/[0.05] text-slate-200'
                    }`}
                  >
                    <p
                      className={`mb-1 text-[10px] font-black ${
                        ownMessage ? 'text-slate-700' : 'text-lime-300'
                      }`}
                    >
                      {ownMessage
                        ? 'You'
                        : message.name}
                    </p>

                    <p className="break-words text-sm">
                      {message.text}
                    </p>

                  </div>
                </div>
              )
            })}

          </div>

          {error && (
            <p className="mx-4 mb-3 rounded-xl bg-rose-400/10 p-3 text-xs text-rose-300 sm:mx-6">
              {error}
            </p>
          )}

          <form
            onSubmit={(event) => void sendMessage(event)}
            className="flex gap-2 border-t border-white/[0.07] p-4 sm:p-5"
          >
            <input
              value={content}
              onChange={(event) => setContent(event.target.value)}
              placeholder="Share your thoughts..."
              aria-label="Chat message"
              maxLength={500}
                            className="min-w-0 flex-1 rounded-xl border border-white/10 bg-black/20 px-4 py-3 text-sm text-white outline-none transition placeholder:text-slate-600 focus:border-lime-300/50 disabled:opacity-50"
            />

            <button
              type="submit"
              disabled={!content.trim()}
              className="grid h-12 w-12 shrink-0 place-items-center rounded-xl bg-lime-300 text-slate-950 transition hover:bg-lime-200 disabled:cursor-not-allowed disabled:opacity-40"
              aria-label="Send message"
            >
              <Send size={17} />
            </button>
          </form>

          <p className="px-5 pb-4 text-[10px] text-slate-600">
            Be respectful. Maximum 500 characters per message.
          </p>
        </>
      )}
    </section>
  )
}