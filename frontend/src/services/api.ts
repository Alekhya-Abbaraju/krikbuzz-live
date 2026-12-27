import axios from 'axios'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '',
  timeout: 10000,
})

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('krikbuzz_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

export type Match = {
  id: number
  team1: string
  team2: string
  venue: string
  matchType: string
  status: string
  startTime: string
}

export type Innings = {
  id: number
  matchId: number
  inningsNumber: number
  battingTeam: string
  totalRuns: number
  wickets: number
  legalBalls: number
}

export type Scoreboard = {
  inningsId: number
  matchId: number
  inningsNumber: number
  battingTeam: string
  totalRuns: number
  wickets: number
  legalBalls: number
  overs: string
  runRate: number
}

export type Ball = {
  id: number
  inningsId: number
  sequenceNumber: number
  overNumber: number
  ballInOver: number
  batter: string
  bowler: string
  runs: number
  extraRuns: number
  extraType: string | null
  wicket: boolean
  wicketType: string | null
  dismissedBatter: string | null
  legalDelivery: boolean
  commentary: string | null
}

export type AuthResponse = {
  accessToken: string
  tokenType: string
  email: string
  role: 'ADMIN' | 'FAN'
  name: string
}

const MATCH = '/api/matches/demo'

export const WS_URL =
  import.meta.env.VITE_WS_BASE_URL ||
  `${location.protocol === 'https:' ? 'wss' : 'ws'}://${location.host}`

export type OpenOver = { innings: number; over: number }
export type ChatMessage = { id: number; name: string; text: string }

export type LiveBall = {
  type: 'ball'
  seq: number
  innings: number
  over: number
  ball: number
  batter: string
  bowler: string
  runs: number
  extraRuns: number
  extraType: string | null
  wicket: boolean
  commentary: string
  score: {
    battingTeam: string
    runs: number
    wickets: number
    overs: string
    runRate: number
    target: number | null
  }
}

export type MatchDetail = {
  team1: string
  team2: string
  status: string
  lastSeq: number
  openOver: OpenOver
}

/** Server error text if there is one. */
export function errorText(error: unknown, fallback: string): string {
  if (axios.isAxiosError(error)) return error.response?.data?.message || fallback
  return fallback
}

export async function getMatch() {
  return (await api.get<MatchDetail>(MATCH)).data
}

export async function authenticate(
  mode: 'login' | 'register',
  email: string,
  password: string,
  name: string,
) {
  const path = mode === 'register' ? '/api/auth/signup' : '/api/auth/login'
  const response = await api.post<{ token: string; user: { email: string; name: string; role: 'ADMIN' | 'FAN' } }>(
    path,
    { email, password, name },
  )
  const { token, user } = response.data
  return { accessToken: token, tokenType: 'Bearer', ...user } as AuthResponse
}

export async function submitPrediction(open: OpenOver, bucket: string) {
  await api.post(`${MATCH}/predictions`, { ...open, bucket })
}

export interface LeaderboardEntry {
  rank: number
  fanId: number
  fanEmail: string
  totalPoints: number
}

export async function getPredictionLeaderboard(_matchId: number): Promise<LeaderboardEntry[]> {
  const response = await api.get<{ rank: number; name: string; points: number }[]>(`${MATCH}/leaderboard`)
  return response.data.map((row) => ({
    rank: row.rank,
    fanId: row.rank,
    fanEmail: row.name,
    totalPoints: row.points,
  }))
}

export type Summary = { innings: number; summary: string; highlights: string[] }

export async function getSummary() {
  const data = (await api.get<Partial<Summary>>(`${MATCH}/summary`)).data
  return data.summary ? (data as Summary) : null
}

export async function getChat() {
  return (await api.get<ChatMessage[]>(`${MATCH}/chat`)).data
}

export async function sendChat(text: string) {
  await api.post(`${MATCH}/chat`, { text })
}

export async function askMatch(question: string) {
  return (await api.post<{ answer: string }>(`${MATCH}/ask`, { question })).data.answer
}

export async function bowlNextBall() {
  await api.post(`${MATCH}/simulate`)
}

export default api
