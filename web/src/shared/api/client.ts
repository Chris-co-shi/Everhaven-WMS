import axios, { AxiosHeaders, CanceledError, type AxiosRequestConfig } from 'axios'
import { useAuthSessionStore, type AuthCredentials } from '@/shared/auth'
import { useLocale } from '@/shared/i18n'

import type { Input, Options, Payload, Route, Schema } from './contract'

type FieldViolation = Schema['com.everhaven.wms.config.WmsExceptionHandler.FieldViolation']
type WireResult<T> = Pick<Schema['WmsFailure'], 'code' | 'message'> & { data: T }

function isViolation(value: unknown): value is FieldViolation {
  return (
    typeof value === 'object' &&
    value !== null &&
    'field' in value &&
    typeof value.field === 'string' &&
    'code' in value &&
    typeof value.code === 'string' &&
    'message' in value &&
    typeof value.message === 'string'
  )
}

function violations(data: unknown): FieldViolation[] {
  return typeof data === 'object' &&
    data !== null &&
    'violations' in data &&
    Array.isArray(data.violations)
    ? data.violations.filter(isViolation)
    : []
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
    readonly requestId?: string,
    readonly violations: readonly FieldViolation[] = [],
  ) {
    super(message)
    this.name = 'ApiError'
  }

  get writeOutcomeUnknown() {
    return this.status === 0 || this.status >= 500 || this.code === 'INVALID_RESPONSE'
  }
}

async function send<T>(
  config: Omit<AxiosRequestConfig, 'headers'> & {
    headers?: Record<string, string>
    onNotModified?: () => T
  },
  credentials?: Pick<AuthCredentials, 'accessToken' | 'tokenType'>,
): Promise<T> {
  const merged = new AxiosHeaders(config.headers)
  merged.set('Accept-Language', useLocale().locale.value)
  if (credentials)
    merged.set('Authorization', `${credentials.tokenType} ${credentials.accessToken}`)

  try {
    const response = await http.request<WireResult<T>>({ ...config, headers: merged })
    const result = response.data
    const requestId = response.headers['x-request-id']
    if (
      !result ||
      typeof result.code !== 'string' ||
      typeof result.message !== 'string' ||
      !('data' in result)
    ) {
      throw new ApiError(response.status, 'INVALID_RESPONSE', '', requestId)
    }
    if (result.code !== 'success')
      throw new ApiError(
        response.status,
        result.code,
        result.message,
        requestId,
        violations(result.data),
      )
    return result.data
  } catch (error) {
    if (axios.isCancel(error)) throw error
    if (axios.isAxiosError<Partial<WireResult<unknown>>>(error)) {
      const response = error.response
      if (response?.status === 304 && config.onNotModified) return config.onNotModified()
      const data = response?.data
      throw new ApiError(
        response?.status ?? 0,
        typeof data?.code === 'string' ? data.code : '',
        typeof data?.message === 'string' ? data.message : '',
        response?.headers['x-request-id'],
        violations(data?.data),
      )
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
    data: { refreshToken: previous.refreshToken } satisfies Input<'post', '/auth/refresh'>,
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

export async function apiRequest<
  M extends 'get' | 'post' | 'put' | 'patch' | 'delete',
  P extends Route<M>,
>(method: M, route: P, options: Options<M, P>): Promise<Payload<M, P>> {
  const store = useAuthSessionStore()
  const session = store.sessionGeneration()
  const checkSession = () => {
    if (options.signal?.aborted || session !== store.sessionGeneration()) throw new CanceledError()
  }
  await refreshIfNeeded()
  const active = store.getSession()
  if (!active) throw new ApiError(401, '', '')
  checkSession()
  try {
    const path = new Map(Object.entries(options.path ?? {}))
    const url = route.replace(/\{([^}]+)\}/g, (_, key: string) => {
      const value = path.get(key)
      if (typeof value !== 'string') throw new TypeError(`缺少路径参数 ${key}`)
      return encodeURIComponent(value)
    })
    const result = await send<Payload<M, P>>({ method, url, ...options }, active)
    checkSession()
    return result
  } catch (error) {
    checkSession()
    if (error instanceof ApiError && error.status === 401) store.clear(active)
    throw error
  }
}

export async function signIn(username: string, password: string) {
  const store = useAuthSessionStore()
  const generation = store.sessionGeneration()
  const credentials = await send<AuthCredentials>({
    url: '/auth/login',
    method: 'POST',
    data: { username, password } satisfies Input<'post', '/auth/login'>,
  })
  if (generation !== store.sessionGeneration()) throw new CanceledError()
  if (!store.accept(credentials)) {
    throw new ApiError(200, 'INVALID_RESPONSE', '')
  }
}

export function completePassword(username: string, temporaryPassword: string, newPassword: string) {
  return send<null>({
    url: '/auth/password/complete',
    method: 'POST',
    data: { username, temporaryPassword, newPassword } satisfies Input<
      'post',
      '/auth/password/complete'
    >,
  })
}

export async function signOut() {
  const store = useAuthSessionStore()
  const active = store.getSession()
  store.clear()
  if (active) await send<null>({ url: '/auth/logout', method: 'POST' }, active)
}
