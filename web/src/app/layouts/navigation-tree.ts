import type { Payload } from '@/shared/api'
import type { Router } from 'vue-router'

type Menu = Payload<'get', '/auth/me/menus'>[number]
export type NavigationNode = Menu & { children: NavigationNode[] }

export function buildNavigation(
  menus: readonly Menu[],
  canVisit: (routeName: string) => boolean,
): NavigationNode[] {
  const nodes = new Map<string, NavigationNode>(
    menus.map((menu) => [menu.id, { ...menu, children: [] }]),
  )
  const roots: NavigationNode[] = []
  for (const node of nodes.values()) {
    if (node.parentId === null) roots.push(node)
    else nodes.get(node.parentId)?.children.push(node)
  }

  function visible(nodes: NavigationNode[]): NavigationNode[] {
    return nodes.filter((node) => {
      node.children = visible(node.children)
      return node.routeName ? canVisit(node.routeName) : node.children.length > 0
    })
  }
  return visible(roots)
}

/** 空的历史 system 页面不是工作入口；菜单展示与默认入口使用同一判定。 */
export function canVisitMenuRoute(
  router: Router,
  name: string,
  can: (permission: string) => boolean,
): boolean {
  if (name === 'system' || !router.hasRoute(name)) return false
  const meta = router.resolve({ name }).meta
  return meta.menu === true && (!meta.permission || can(meta.permission))
}

export function navigationPath(
  nodes: readonly NavigationNode[],
  routeName: unknown,
): NavigationNode[] {
  for (const node of nodes) {
    if (node.routeName && node.routeName === routeName) return [node]
    const path = navigationPath(node.children, routeName)
    if (path.length) return [node, ...path]
  }
  return []
}

/** 菜单已经由服务端过滤，按业务树顺序寻找首个真实功能；不使用隐藏的空页兜底。 */
export function firstNavigationRoute(nodes: readonly NavigationNode[]): string | undefined {
  for (const node of nodes) {
    if (node.routeName) return node.routeName
    const name = firstNavigationRoute(node.children)
    if (name) return name
  }
  return undefined
}

/** 恢复显式授权路由；没有目标时才按服务端菜单顺序选择工作入口。 */
export function resolveLandingRoute(
  router: Router,
  menus: readonly Menu[],
  target: unknown,
  can: (permission: string) => boolean,
): string | undefined {
  const canVisit = (name: string) => canVisitMenuRoute(router, name, can)
  if (typeof target === 'string' && canVisit(target)) return target
  return firstNavigationRoute(buildNavigation(menus, canVisit))
}
