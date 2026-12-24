import { useEffect, useRef, useState } from 'react'
import { MessageCircle, Send, Wifi, WifiOff } from 'lucide-react'

type ChatMessage = {
  id: number
  matchId: number
  senderId: number
  senderEmail: string
  content: string
  createdAt: string
}

type Props = {
  matchId: number | null
  token: string | null
  role: 'ADMIN' | 'FAN' | null
}

type ServerEvent = {
  type: string
  message?: ChatMessage | string
  messages?: ChatMessage[]
}

export default function FanZoneChat({ matchId, token, role }: Props) {
  const [messages, setMessages] = useState<ChatMessage[]>([])
  const [content, setContent] = useState('')
  const [connected, setConnected] = useState(false)
  const [authenticated, setAuthenticated] = useState(false)
  const [error, setError] = useState('')

  const socketRef = useRef<WebSocket | null>(null)
  const bottomRef = useRef<HTMLDivElement | null>(null)

  useEffect(() => {
    setMessages([])
    setConnected(false)
    setAuthenticated(false)
    setError('')

    if (!matchId || !token || role !== 'FAN') {
      return
    }

    const base =
      import.meta.env.VITE_WS_BASE_URL || 'ws://localhost:8080'

    const socket = new WebSocket(`${base}/ws/chat`)
    socketRef.current = socket

    socket.onopen = () => {
      setConnected(true)

      socket.send(
        JSON.stringify({
          type: 'AUTH',
          token,
          matchId,
        }),
      )
    }

    socket.onmessage = (event) => {
      try {
        const data = JSON.parse(event.data) as ServerEvent

        if (data.type === 'AUTHENTICATED') {
          setAuthenticated(true)
          setError('')
        }

        if (data.type === 'HISTORY' && Array.isArray(data.messages)) {
          setMessages(data.messages)
        }

        if (data.type === 'MESSAGE' && data.message &&
            typeof data.message === 'object') {
          const incoming = data.message as ChatMessage

          setMessages((previous) => {
            if (previous.some((message) => message.id === incoming.id)) {
              return previous
            }

            return [...previous, incoming]
          })
        }

        if (data.type === 'ERROR') {
          setError(
            typeof data.message === 'string'
              ? data.message
              : 'Unable to process chat message',
          )
        }
      } catch {
        setError('Unable to read chat response')
      }
    }

    socket.onerror = () => {
      setError('Chat connection failed')
    }

    socket.onclose = () => {
      setConnected(false)
      setAuthenticated(false)
    }

    return () => {
      socket.close()
      socketRef.current = null
    }
  }, [matchId, token, role])

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages])

  function sendMessage(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault()

    const trimmed = content.trim()

    if (!trimmed || !authenticated || !socketRef.current) {
      return
    }

    if (trimmed.length > 500) {
      setError('Message cannot exceed 500 characters')
      return
    }

    socketRef.current.send(
      JSON.stringify({
        type: 'CHAT',
        content: trimmed,
      }),
    )

    setContent('')
    setError('')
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

      {!matchId ? (
        <div className="p-8 text-center text-sm text-slate-500">
          Select a match to join its fan conversation.
        </div>
      ) : role !== 'FAN' ? (
        <div className="p-8 text-center">
          <p className="text-sm font-bold text-slate-300">
            Sign in with a FAN account to join the chat.
          </p>
        </div>
      ) : (
        <>
          <div className="h-[360px] space-y-3 overflow-y-auto p-4 sm:p-6">

            {!authenticated && (
              <p className="text-center text-xs text-slate-500">
                Connecting to match chat...
              </p>
            )}

            {authenticated && messages.length === 0 && (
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
              const ownMessage =
                message.senderEmail.toLowerCase() ===
                (JSON.parse(
                  localStorage.getItem('krikbuzz_user') || '{}',
                ).email || '').toLowerCase()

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
                        : message.senderEmail.split('@')[0]}
                    </p>

                    <p className="break-words text-sm">
                      {message.content}
                    </p>

                    <p
                      className={`mt-2 text-right text-[9px] ${
                        ownMessage ? 'text-slate-600' : 'text-slate-500'
                      }`}
                    >
                      {new Date(message.createdAt).toLocaleTimeString([], {
                        hour: '2-digit',
                        minute: '2-digit',
                      })}
                    </p>
                  </div>
                </div>
              )
            })}

            <div ref={bottomRef} />
          </div>

          {error && (
            <p className="mx-4 mb-3 rounded-xl bg-rose-400/10 p-3 text-xs text-rose-300 sm:mx-6">
              {error}
            </p>
          )}

          <form
            onSubmit={sendMessage}
            className="flex gap-2 border-t border-white/[0.07] p-4 sm:p-5"
          >
            <input
              value={content}
              onChange={(event) => setContent(event.target.value)}
              placeholder={
                authenticated
                  ? 'Share your thoughts...'
                  : 'Connecting...'
              }
              maxLength={500}
              disabled={!authenticated}
              className="min-w-0 flex-1 rounded-xl border border-white/10 bg-black/20 px-4 py-3 text-sm text-white outline-none transition placeholder:text-slate-600 focus:border-lime-300/50 disabled:opacity-50"
            />

            <button
              type="submit"
              disabled={!authenticated || !content.trim()}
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