import axios from 'axios'
import { ElMessage } from 'element-plus'

// 生产构建时通过 VITE_API_BASE_URL 指向公网后端地址；本地开发默认走同源 /api（由 Vite 代理转发）
const request = axios.create({ baseURL: import.meta.env.VITE_API_BASE_URL || '/api', timeout: 15000 })

request.interceptors.request.use((config) => {
  const token = localStorage.getItem('lab_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

request.interceptors.response.use(
  (response) => response.data.data,
  (error) => {
    const payload = error.response?.data
    const message = payload?.message || '网络连接异常，请稍后重试'
    if (error.response?.status === 401 && !error.config?.url?.includes('/auth/login')) {
      localStorage.removeItem('lab_token')
      localStorage.removeItem('lab_user')
      if (window.location.pathname !== '/login') window.location.href = '/login'
    }
    ElMessage.error(message)
    error.code = payload?.code
    error.traceId = payload?.traceId
    return Promise.reject(error)
  }
)

export const authApi = {
  login: (data) => request.post('/auth/login', data)
}

export const equipmentApi = {
  list: (params) => request.get('/equipments', { params }),
  create: (data, key) => request.post('/equipments', data, { headers: { 'Idempotency-Key': key } }),
  update: (id, data) => request.patch(`/equipments/${id}`, data)
}

export const borrowApi = {
  create: (data, key) => request.post('/borrow-requests', data, { headers: { 'Idempotency-Key': key } }),
  mine: (params) => request.get('/borrow-requests/me', { params }),
  list: (params) => request.get('/borrow-requests', { params }),
  detail: (id) => request.get(`/borrow-requests/${id}`),
  cancel: (id) => request.post(`/borrow-requests/${id}/cancel`),
  review: (id, data) => request.post(`/borrow-requests/${id}/review`, data),
  pickup: (id) => request.post(`/borrow-requests/${id}/pickup`),
  return: (id) => request.post(`/borrow-requests/${id}/return`)
}

export function idempotencyKey() {
  return window.crypto?.randomUUID?.() || `${Date.now()}-${Math.random().toString(16).slice(2)}`
}
