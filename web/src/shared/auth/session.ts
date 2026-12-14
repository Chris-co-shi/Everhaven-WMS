import type { Payload } from '../api/contract'
import { defineStore } from 'pinia'
import { ref, shallowRef } from 'vue'

export type AuthCredentials = Payload<'post', '/auth/login'>
type SessionContext = Payload<'get', '/auth/me'> & { menus: Payload<'get', '/auth/me/menus'> }
type SessionStatus =
  'initializing' | 'anonymous' | 'authenticated' | 'ready' | 'expired' | 'unavailable'

export const useAuthSessionStore = defineStore('wms-auth', () => {
  const status = ref<SessionStatus>('initializing')
  const generation = ref(0)
  const authorizationRevision = ref(0)
  const context = shallowRef<SessionContext>()
  const logoutUnconfirmed = ref(false)
  // 令牌仅存在该标签页闭包中，不进入 Pinia 状态和浏览器存储。
  let current: { accessToken: string; tokenType: 'Bearer'; expiresAt: number } | undefined
  let controller = new AbortController()

  function reset(next: SessionStatus) {
    controller.abort()
    controller = new AbortController()
    current = undefined
    context.value = undefined
    status.value = next
    generation.value++
  }

  function accept(credentials: AuthCredentials) {
    if (
      !credentials ||
      typeof credentials.accessToken !== 'string' ||
      !credentials.accessToken ||
      credentials.tokenType !== 'Bearer' ||
      !Number.isFinite(credentials.expiresIn) ||
      credentials.expiresIn <= 0
    )
      return false
    current = {
      accessToken: credentials.accessToken,
      tokenType: 'Bearer',
      expiresAt: Date.now() + credentials.expiresIn * 1000,
    }
    if (!context.value) status.value = 'authenticated'
    return true
  }

  function setContext(value: SessionContext) {
    const previous = context.value
    if (
      previous &&
      (previous.id !== value.id ||
        previous.permissions.some((code) => !value.permissions.includes(code)))
    ) {
      invalidateAuthorization()
    }
    context.value = value
    status.value = 'ready'
  }

  function invalidateAuthorization() {
    controller.abort()
    controller = new AbortController()
    authorizationRevision.value++
  }

  function contextUnavailable() {
    if (context.value) invalidateAuthorization()
    context.value = undefined
    status.value = 'unavailable'
  }

  function can(permission: string) {
    return status.value === 'ready' && context.value?.permissions.includes(permission) === true
  }

  return {
    status,
    context,
    generation,
    authorizationRevision,
    logoutUnconfirmed,
    getSession: () => current,
    signal: () => controller.signal,
    reset,
    accept,
    setContext,
    contextUnavailable,
    can,
  }
})
