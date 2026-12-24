import axios from 'axios'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080',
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
}

export async function getHealth() {
  const response = await api.get<{ status: string }>('/api/health')
  return response.data
}

export async function getMatches() {
  const response = await api.get<Match[]>('/api/matches')
  return response.data
}

export async function getInnings(matchId: number) {
  const response = await api.get<Innings[]>(`/api/innings/match/${matchId}`)
  return response.data
}

export async function getScoreboard(inningsId: number) {
  const response = await api.get<Scoreboard>(`/api/scoreboard/innings/${inningsId}`)
  return response.data
}

export async function getBalls(inningsId: number) {
  const response = await api.get<Ball[]>(`/api/balls/innings/${inningsId}`)
  return response.data
}

export async function authenticate(
  mode: 'login' | 'register',
  email: string,
  password: string,
) {
  const response = await api.post<AuthResponse>(`/api/auth/${mode}`, { email, password })
  return response.data
}

export async function submitPrediction(inningsId: number, predictedRuns: number) {
  const response = await api.post(`/api/predictions/innings/${inningsId}`, { predictedRuns })
  return response.data
}


export interface LeaderboardEntry {
  rank: number
  fanId: number
  fanEmail: string
  totalPoints: number
}

export async function getPredictionLeaderboard(matchId: number) {
  const response = await api.get<LeaderboardEntry[]>(
    `/api/predictions/leaderboard/matches/${matchId}`
  )

  return response.data
}


export type RecordBallRequest = {
  batter: string
  bowler: string
  runs: number
  extraRuns: number
  extraType: 'WIDE' | 'NO_BALL' | 'BYE' | 'LEG_BYE' | null
  wicket: boolean
  wicketType: string | null
  dismissedBatter: string | null
  legalDelivery: boolean
  commentary: string | null
}

export async function recordBall(
  inningsId: number,
  ball: RecordBallRequest,
) {
  const response = await api.post<Ball>(
    `/api/balls/innings/${inningsId}`,
    ball,
  )
  return response.data
}


export default api
