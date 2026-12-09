import axios, { type AxiosRequestConfig } from 'axios'
import { useAuthSessionStore, type AuthCredentials } from '@/core/auth/session'
import { useLocale } from '@/core/i18n/locale'

interface Result<T> {
  code: string
  message: string
  data: T
}

const http = axios.create({
  baseURL: '/api',
  timeout: 15_000,
  allowAbsoluteUrls: false,
})

let refreshInFlight:
  | {
      token: string
      promise: Promise<void>
    }
  | undefined

export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
    message: string,
  ) {
    super(message)
    this.name = 'ApiError'
  }

  get writeOutcomeUnknown() {
    return this.status === 0 || this.status >= 500 || this.code === 'INVALID_RESPONSE'
  }
}

async function send<T>(
  config: AxiosRequestConfig,
  credentials?: Pick<AuthCredentials, 'accessToken' | 'tokenType'>,
): Promise<T> {
  const headers: Record<string, string> = { 'Accept-Language': useLocale().locale.value }
  if (credentials) headers.Authorization = `${credentials.tokenType} ${credentials.accessToken}`

  try {
    const response = await http.request<Result<T>>({ ...config, headers })
    const result = response.data
    if (
      !result ||
      typeof result.code !== 'string' ||
      typeof result.message !== 'string' ||
      !('data' in result)
    ) {
      throw new ApiError(response.status, 'INVALID_RESPONSE', '')
    }
    if (result.code !== 'success') throw new ApiError(response.status, result.code, result.message)
    return result.data
  } catch (error) {
    if (axios.isCancel(error)) throw error
    if (axios.isAxiosError<Result<unknown>>(error)) {
      const data = error.response?.data
      throw new ApiError(error.response?.status ?? 0, data?.code ?? '', data?.message ?? '')
    }
    throw error
  }
}

async function refreshIfNeeded() {
  const store = useAuthSessionStore()
  const previous = store.getSession()
  if (!previous?.refreshToken || previous.expiresAt > Date.now() + 10_000) return
  if (refreshInFlight?.token === previous.accessToken) return refreshInFlight.promise
  const pending = send<AuthCredentials>({
    url: '/auth/refresh',
    method: 'POST',
    data: { refreshToken: previous.refreshToken },
  })
    .then((credentials) => {
      if (!store.accept(credentials, previous)) store.clear(previous)
    })
    .catch(() => {
      // 刷新凭据只能使用一次，失败后由用户重新登录。
      store.clear(previous)
    })
    .finally(() => {
      if (refreshInFlight?.promise === pending) refreshInFlight = undefined
    })
  refreshInFlight = { token: previous.accessToken, promise: pending }
  await pending
}

export async function apiRequest<T>(config: AxiosRequestConfig): Promise<T> {
  await refreshIfNeeded()
  const store = useAuthSessionStore()
  const active = store.getSession()
  if (!active) throw new ApiError(401, '', '')
  try {
    return await send<T>(config, active)
  } catch (error) {
    if (error instanceof ApiError && error.status === 401) store.clear(active)
    throw error
  }
}

export async function signIn(username: string, password: string) {
  const credentials = await send<AuthCredentials>({
    url: '/auth/login',
    method: 'POST',
    data: { username, password },
  })
  if (!useAuthSessionStore().accept(credentials)) {
    throw new ApiError(200, 'INVALID_RESPONSE', '')
  }
}

export function completePassword(username: string, temporaryPassword: string, newPassword: string) {
  return send<null>({
    url: '/auth/password/complete',
    method: 'POST',
    data: { username, temporaryPassword, newPassword },
  })
}

export async function signOut() {
  const store = useAuthSessionStore()
  const active = store.getSession()
  store.clear()
  if (active) await send<null>({ url: '/auth/logout', method: 'POST' }, active)
}
