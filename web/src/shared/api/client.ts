import axios, { AxiosHeaders, CanceledError, type AxiosRequestConfig } from 'axios'
import { useAuthSessionStore, type AuthCredentials } from '@/shared/auth'
import { useLocale } from '@/shared/i18n'
import { reportDiagnostic } from '@/shared/lib/diagnostics'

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
    onETag?: (value: string) => void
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
      reportDiagnostic('invalid-api-response', requestId)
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
    const etag: unknown = response.headers.etag
    if (typeof etag === 'string') config.onETag?.(etag)
    return result.data
  } catch (error) {
    if (axios.isCancel(error)) throw error
    if (axios.isAxiosError<Partial<WireResult<unknown>>>(error)) {
      const response = error.response
      if (response?.status === 304 && config.onNotModified) return config.onNotModified()
      if (!response) {
        const kind =
          error.code === 'ECONNABORTED' || error.code === 'ETIMEDOUT'
            ? 'api-timeout'
            : navigator.onLine
              ? 'api-network'
              : 'api-offline'
        reportDiagnostic(kind)
      } else if (response.status >= 500) {
        reportDiagnostic('api-server-error', response.headers['x-request-id'])
      }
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

// 标签页共享非敏感的身份代次标记。Web Lock 串行化所有会修改 Cookie 的操作。
const markerKey = 'everhaven-wms.auth.identity'
const cookieLock = 'everhaven-wms.auth.cookie'
const csrf = { 'X-WMS-CSRF': '1' }
let marker: string | null = null
let channel: BroadcastChannel | undefined
let refreshInFlight: { generation: number; promise: Promise<void> } | undefined

function markerActive(value: string | null) {
  return value?.startsWith('active:') === true
}

function publish(active: boolean) {
  marker = (active ? 'active:' : 'closed:') + crypto.randomUUID()
  localStorage.setItem(markerKey, marker)
  channel?.postMessage('changed')
}

function synchronize() {
  const latest = localStorage.getItem(markerKey)
  if (latest !== marker) {
    marker = latest
    const store = useAuthSessionStore()
    store.logoutUnconfirmed = false
    store.reset(markerActive(latest) ? 'initializing' : 'anonymous')
    if (markerActive(latest)) void restoreSession()
  }
}

function checkGeneration(generation: number) {
  synchronize()
  if (generation !== useAuthSessionStore().generation) throw new CanceledError()
}

function withCookieLock<T>(operation: () => Promise<T>): Promise<T> {
  if (!navigator.locks) return Promise.reject(new ApiError(0, 'AUTH_COORDINATION_UNAVAILABLE', ''))
  return navigator.locks.request(cookieLock, operation)
}

function freshToken() {
  const current = useAuthSessionStore().getSession()
  return current && current.expiresAt > Date.now() + 10_000
}

async function refreshSession() {
  const store = useAuthSessionStore()
  const generation = store.generation
  if (freshToken()) return
  if (refreshInFlight?.generation === generation) return refreshInFlight.promise
  const promise = withCookieLock(async () => {
    checkGeneration(generation)
    if (freshToken()) return
    try {
      const credentials = await send<AuthCredentials>({
        method: 'POST',
        url: '/auth/refresh',
        headers: csrf,
      })
      checkGeneration(generation)
      if (!store.accept(credentials)) throw new ApiError(200, 'INVALID_RESPONSE', '')
    } catch (error) {
      checkGeneration(generation)
      const denied = error instanceof ApiError && error.status === 401
      const anonymous = denied && !markerActive(marker) && !store.getSession()
      // 无法判断轮换是否已提交时，禁止后续标签页/页面重放旧凭据。
      publish(false)
      store.reset(anonymous ? 'anonymous' : denied ? 'expired' : 'unavailable')
      throw error
    }
  })
  refreshInFlight = { generation, promise }
  try {
    await promise
  } finally {
    if (refreshInFlight?.promise === promise) refreshInFlight = undefined
  }
}

async function readContext() {
  const store = useAuthSessionStore()
  const generation = store.generation
  const active = store.getSession()
  if (!active) throw new ApiError(401, '', '')
  try {
    const config = { method: 'GET', signal: store.signal() }
    const [me, menus] = await Promise.all([
      send<Payload<'get', '/auth/me'>>({ ...config, url: '/auth/me' }, active),
      send<Payload<'get', '/auth/me/menus'>>({ ...config, url: '/auth/me/menus' }, active),
    ])
    checkGeneration(generation)
    if (typeof me?.id !== 'string' || !Array.isArray(me.permissions) || !Array.isArray(menus))
      throw new ApiError(200, 'INVALID_RESPONSE', '')
    store.setContext({ ...me, menus })
  } catch (error) {
    checkGeneration(generation)
    if (error instanceof ApiError && error.status === 401) store.reset('expired')
    else store.contextUnavailable()
    throw error
  }
}

export async function reloadSessionContext() {
  await refreshSession()
  await readContext()
}

export async function restoreSession() {
  const store = useAuthSessionStore()
  if (!store.getSession() && marker !== null && !markerActive(marker)) {
    if (store.status === 'initializing') store.reset('anonymous')
    return
  }
  try {
    await reloadSessionContext()
  } catch (error) {
    if (store.status === 'initializing' && !axios.isCancel(error)) store.contextUnavailable()
  }
}

export function initializeSession() {
  const store = useAuthSessionStore()
  try {
    // 清理旧版标签页曾保存的访问凭据。
    sessionStorage.removeItem('everhaven-wms.auth.session')
    marker = localStorage.getItem(markerKey)
    if (typeof BroadcastChannel !== 'undefined') {
      channel = new BroadcastChannel(cookieLock)
      channel.onmessage = synchronize
    }
    window.addEventListener('storage', (event) => {
      if (event.key === markerKey || event.key === null) synchronize()
    })
    window.addEventListener('pageshow', synchronize)
  } catch {
    store.contextUnavailable()
    return Promise.resolve()
  }
  return restoreSession()
}

export function publicResource<
  P extends '/i18n/runtime/locales' | '/i18n/runtime/bootstrap' | '/system/preferences/startup',
>(route: P, options: Options<'get', P>): Promise<Payload<'get', P>> {
  return send<Payload<'get', P>>({ ...options, method: 'get', url: route })
}

export async function apiRequest<
  M extends 'get' | 'post' | 'put' | 'patch' | 'delete',
  P extends Route<M>,
>(method: M, route: P, options: Options<M, P>): Promise<Payload<M, P>> {
  synchronize()
  const store = useAuthSessionStore()
  const generation = store.generation
  if (!store.getSession() || store.status !== 'ready') throw new ApiError(401, '', '')
  await refreshSession()
  checkGeneration(generation)
  const active = store.getSession()
  const signal = options.signal ? AbortSignal.any([store.signal(), options.signal]) : store.signal()
  signal.throwIfAborted()
  const path = new Map(Object.entries(options.path ?? {}))
  const url = route.replace(/\{([^}]+)\}/g, (_, key: string) => {
    const value = path.get(key)
    if (typeof value !== 'string') throw new TypeError(`缺少路径参数 ${key}`)
    return encodeURIComponent(value)
  })
  try {
    const result = await send<Payload<M, P>>({ ...options, method, url, signal }, active)
    checkGeneration(generation)
    signal.throwIfAborted()
    return result
  } catch (error) {
    checkGeneration(generation)
    signal.throwIfAborted()
    if (error instanceof ApiError && error.status === 401 && store.getSession() === active)
      store.reset('expired')
    if (error instanceof ApiError && error.status === 403) await readContext()
    throw error
  }
}

async function revokeCookie() {
  try {
    await send<null>({ method: 'POST', url: '/auth/logout', headers: csrf })
  } catch (error) {
    if (!(error instanceof ApiError && error.status === 401)) throw error
  }
}

export async function signIn(username: string, password: string) {
  synchronize()
  const store = useAuthSessionStore()
  const generation = store.generation
  await withCookieLock(async () => {
    checkGeneration(generation)
    store.reset('anonymous')
    publish(false)
    // 服务端在登录成功的同一事务中撤销 Cookie 对应的旧会话。
    const credentials = await send<AuthCredentials>({
      url: '/auth/login',
      method: 'POST',
      headers: csrf,
      data: { username, password } satisfies Input<'post', '/auth/login'>,
    })
    if (!store.accept(credentials)) throw new ApiError(200, 'INVALID_RESPONSE', '')
    store.logoutUnconfirmed = false
    publish(true)
  })
  await readContext()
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
  synchronize()
  const store = useAuthSessionStore()
  const expectedMarker = marker
  store.reset('anonymous')
  try {
    await withCookieLock(async () => {
      synchronize()
      if (marker !== expectedMarker) return
      publish(false)
      await revokeCookie()
    })
  } catch (error) {
    store.logoutUnconfirmed = true
    throw error
  }
}
