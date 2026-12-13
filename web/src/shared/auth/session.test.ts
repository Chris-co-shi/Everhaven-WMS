import { createPinia, setActivePinia } from 'pinia'
import { describe, expect, it } from 'vitest'
import { useAuthSessionStore } from './session'

const account = {
  id: '86366001',
  displayName: 'Member',
  username: 'member',
  enabled: true,
  roles: [],
  menus: [],
}

describe('请求时授权与身份隔离', () => {
  it('授权减少时终止旧请求并保留当前登录代次', () => {
    setActivePinia(createPinia())
    const session = useAuthSessionStore()
    session.setContext({ ...account, permissions: ['auth:user:read'] })
    const signal = session.signal()
    const before = session.generation
    session.setContext({ ...account, permissions: [] })
    expect(signal.aborted).toBe(true)
    expect(session.signal().aborted).toBe(false)
    expect(session.authorizationRevision).toBe(1)
    expect(session.generation).toBe(before)
    expect(session.can('auth:user:read')).toBe(false)
  })

  it('同一身份且权限未减少时保留当前请求', () => {
    setActivePinia(createPinia())
    const session = useAuthSessionStore()
    session.setContext({ ...account, permissions: ['auth:user:read'] })
    const signal = session.signal()
    session.setContext({ ...account, permissions: ['auth:user:read', 'auth:role:read'] })
    expect(signal.aborted).toBe(false)
    expect(session.authorizationRevision).toBe(0)
  })
})
