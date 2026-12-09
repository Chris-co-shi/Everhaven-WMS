import type { Schema } from '../api/contract'
import { defineStore } from 'pinia'
import { computed, shallowRef } from 'vue'

export const AUTH_SESSION_STORAGE_KEY = 'everhaven-wms.auth.session'

export type AuthCredentials = Schema['com.everhaven.wms.system.auth.dto.AuthLoginResponse']

interface StoredSession {
  accessToken: string
  tokenType: 'Bearer'
  expiresAt: number
}

interface AuthSession extends StoredSession {
  refreshToken?: string
}

function readStoredSession(): StoredSession | undefined {
  try {
    const entry = window.sessionStorage.getItem(AUTH_SESSION_STORAGE_KEY)
    const value: Partial<StoredSession> | null = entry ? JSON.parse(entry) : null
    if (
      typeof value?.accessToken === 'string' &&
      value.accessToken &&
      value.tokenType === 'Bearer' &&
      typeof value.expiresAt === 'number' &&
      Number.isFinite(value.expiresAt) &&
      value.expiresAt > Date.now()
    ) {
      return {
        accessToken: value.accessToken,
        tokenType: value.tokenType,
        expiresAt: value.expiresAt,
      }
    }
  } catch {
    // 损坏或不可读的会话不能继续作为认证凭据使用。
  }
  return undefined
}

/** 沿用 MOM 的标签页恢复方式。WMS 的一次性刷新凭据留在内存。 */
export const useAuthSessionStore = defineStore('wms-auth', () => {
  // 令牌只通过 HTTP 边界读取，不作为可序列化的 Pinia 状态暴露。
  let generation = 0
  const current = shallowRef<AuthSession>()
  const authenticated = computed(() => current.value !== undefined)

  function clear(expected?: Readonly<AuthSession>) {
    if (expected && current.value !== expected) return
    generation++
    current.value = undefined
    try {
      window.sessionStorage.removeItem(AUTH_SESSION_STORAGE_KEY)
    } catch {
      // 浏览器禁止存储时仍清理当前页面的凭据。
    }
  }

  function restore() {
    const stored = readStoredSession()
    if (stored) {
      generation++
      current.value = stored
    } else clear()
  }

  function getSession(): Readonly<AuthSession> | undefined {
    const session = current.value
    if (session && session.expiresAt <= Date.now() && !session.refreshToken) {
      clear(session)
      return undefined
    }
    return session
  }

  function accept(credentials: AuthCredentials, expected?: Readonly<AuthSession>): boolean {
    if (expected && current.value !== expected) return false
    if (
      typeof credentials?.accessToken !== 'string' ||
      !credentials.accessToken ||
      credentials.tokenType !== 'Bearer' ||
      typeof credentials.refreshToken !== 'string' ||
      !credentials.refreshToken ||
      !Number.isFinite(credentials.expiresIn) ||
      credentials.expiresIn <= 0
    )
      return false

    const stored: StoredSession = {
      accessToken: credentials.accessToken,
      tokenType: credentials.tokenType,
      expiresAt: Date.now() + credentials.expiresIn * 1000,
    }
    if (!expected) generation++
    current.value = { ...stored, refreshToken: credentials.refreshToken }
    try {
      window.sessionStorage.setItem(AUTH_SESSION_STORAGE_KEY, JSON.stringify(stored))
    } catch {
      // 存储不可用时，会话仍可在当前页面使用。
    }
    return true
  }

  return { authenticated, sessionGeneration: () => generation, restore, getSession, accept, clear }
})
