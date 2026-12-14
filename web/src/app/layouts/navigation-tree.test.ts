import { describe, expect, it } from 'vitest'
import { createMemoryHistory, createRouter } from 'vue-router'
import type { Payload } from '@/shared/api'
import {
  buildNavigation,
  canVisitMenuRoute,
  navigationPath,
  resolveLandingRoute,
} from './navigation-tree'

type Menu = Payload<'get', '/auth/me/menus'>[number]

const router = createRouter({
  history: createMemoryHistory(),
  routes: [
    { path: '/', name: 'home', component: {} },
    { path: '/system', name: 'system', redirect: '/' },
    { path: '/categories', name: 'uom-categories', component: {}, meta: { menu: true } },
    { path: '/messages', name: 'messages', component: {}, meta: { menu: true } },
    {
      path: '/users',
      name: 'users',
      component: {},
      meta: { menu: true, permission: 'auth:user:read' },
    },
  ],
})

function menu(id: string, parentId: string | null, routeName: string | null): Menu {
  return {
    id,
    parentId,
    routeName,
    code: id,
    messageKey: id,
    type: routeName ? 'PAGE' : 'GROUP',
    enabled: true,
    visible: true,
    permissionCode: null,
    icon: null,
    sortOrder: 0,
    version: 0,
  }
}

const menus = [
  menu('legacy', null, 'system'),
  menu('master', null, null),
  menu('unit', 'master', 'uom-categories'),
  menu('admin', null, null),
  menu('manage', 'admin', 'users'),
]
const denied = () => false

describe('U2 真实路由与菜单入口', () => {
  it('恢复合法授权原目标，拒绝未知路由和无权原目标', () => {
    expect(resolveLandingRoute(router, menus, 'messages', denied)).toBe('messages')
    expect(resolveLandingRoute(router, menus, 'users', denied)).toBe('uom-categories')
    expect(resolveLandingRoute(router, menus, 'https://example.invalid', denied)).toBe(
      'uom-categories',
    )
    expect(resolveLandingRoute(router, menus, 'users', () => true)).toBe('users')
    expect(resolveLandingRoute(router, menus, 'menus', denied)).toBe('uom-categories')
  })

  it('过滤历史空页和无权分组，保留真实业务祖先', () => {
    const tree = buildNavigation(menus, (name) => canVisitMenuRoute(router, name, denied))
    expect(tree.map((node) => node.id)).toEqual(['master'])
    expect(navigationPath(tree, 'uom-categories').map((node) => node.id)).toEqual([
      'master',
      'unit',
    ])
    expect(navigationPath(tree, 'users')).toEqual([])
  })

  it('无可用功能时不跳转到 system 或其他硬编码页面', () => {
    expect(resolveLandingRoute(router, [], undefined, denied)).toBeUndefined()
    expect(
      resolveLandingRoute(router, [menu('legacy', null, 'system')], 'system', denied),
    ).toBeUndefined()
    expect(resolveLandingRoute(router, menus.slice(3), 'users', denied)).toBeUndefined()
  })
})
