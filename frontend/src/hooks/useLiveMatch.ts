import { useEffect, useRef, useState } from 'react'
import { WS_URL, getChat, getMatch, getSummary, type ChatMessage, type Summary, type LiveBall, type MatchDetail } from '../services/api'

/** One WebSocket for balls, commentary and chat. Reconnects from the last seq received. */
export function useLiveMatch() {
  const [match, setMatch] = useState<MatchDetail | null>(null)
  const [balls, setBalls] = useState<LiveBall[]>([])
  const [chat, setChat] = useState<ChatMessage[]>([])
  const [summary, setSummary] = useState<Summary | null>(null)
  const [online, setOnline] = useState(false)
  const lastSeq = useRef<number | null>(null)

  useEffect(() => {
    let socket: WebSocket | undefined
    let timer = 0
    let delay = 500
    let stopped = false

    const addChat = (items: ChatMessage[]) =>
      setChat((old) =>
        [...new Map([...old, ...items].map((m) => [m.id, m])).values()]
          .sort((a, b) => a.id - b.id)
          .slice(-50),
      )

    const refresh = () => getMatch().then(setMatch).catch(() => {})
    void refresh()
    const poll = window.setInterval(refresh, 3000)

    async function connect() {
      try {
        if (lastSeq.current === null) lastSeq.current = Math.max(0, (await getMatch()).lastSeq - 30)
        getChat().then(addChat).catch(() => {})
        getSummary().then(setSummary).catch(() => {})
      } catch {
        if (!stopped) timer = window.setTimeout(connect, 3000)
        return
      }
      if (stopped) return
      socket = new WebSocket(`${WS_URL}/ws?matchId=demo&since=${lastSeq.current}`)
      socket.onopen = () => {
        setOnline(true)
        delay = 500
      }
      socket.onmessage = (event) => {
        const data = JSON.parse(event.data)
        if (data.type === 'ball') {
          lastSeq.current = data.seq
          setBalls((old) => [...old, data as LiveBall].slice(-60))
        } else if (data.type === 'commentary') {
          setBalls((old) => old.map((b) => (b.seq === data.seq ? { ...b, commentary: data.text } : b)))
        } else if (data.type === 'summary') {
          setSummary(data as Summary)
        } else if (data.type === 'chat') {
          addChat([data as ChatMessage])
        }
      }
      socket.onclose = () => {
        setOnline(false)
        if (stopped) return
        timer = window.setTimeout(connect, delay)
        delay = Math.min(delay * 2, 8000)
      }
    }
    void connect()

    return () => {
      stopped = true
      window.clearTimeout(timer)
      window.clearInterval(poll)
      socket?.close()
    }
  }, [])

  return { match, balls, chat, summary, online }
}
