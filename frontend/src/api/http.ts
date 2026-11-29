import axios, { type AxiosRequestConfig } from 'axios'
import type { ApiResult } from './types'
import { toast } from '@/components/ui/toast'

export class ApiError extends Error {
  constructor(
    public code: number,
    message: string,
  ) {
    super(message)
  }
}

const instance = axios.create({
  baseURL: '/api',
  timeout: 60_000,
})

// 请求拦截：统一注入用户标识（接入登录后换成 Authorization: Bearer <token>）
instance.interceptors.request.use((config) => {
  config.headers.set('X-User-Id', localStorage.getItem('userId') ?? '1')
  return config
})

// 响应拦截：解包 Result<T>，业务错误统一提示，调用方只关心 data
instance.interceptors.response.use(
  (resp) => {
    const body = resp.data as ApiResult<unknown>
    if (body && typeof body.code === 'number' && body.code !== 0) {
      toast.error(body.message)
      return Promise.reject(new ApiError(body.code, body.message))
    }
    return resp
  },
  (err) => {
    const msg =
      err.response?.data?.message ?? (err.code === 'ECONNABORTED' ? '请求超时' : '网络异常')
    toast.error(msg)
    return Promise.reject(new ApiError(err.response?.status ?? -1, msg))
  },
)

export async function request<T>(config: AxiosRequestConfig): Promise<T> {
  const resp = await instance.request<ApiResult<T>>(config)
  return resp.data.data
}

export const http = {
  get: <T>(url: string, params?: object) => request<T>({ url, method: 'GET', params }),
  post: <T>(url: string, data?: unknown, config?: AxiosRequestConfig) =>
    request<T>({ url, method: 'POST', data, ...config }),
  patch: <T>(url: string, data?: unknown) => request<T>({ url, method: 'PATCH', data }),
  delete: <T>(url: string) => request<T>({ url, method: 'DELETE' }),
}
