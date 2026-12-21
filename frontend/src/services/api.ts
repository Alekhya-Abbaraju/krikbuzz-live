import axios from 'axios'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080',
  timeout: 5000,
})

export async function getHealth(): Promise<{ status: string }> {
  const response = await api.get<{ status: string }>('/api/health')
  return response.data
}

export default api
