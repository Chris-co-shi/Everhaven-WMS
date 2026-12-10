import type { Payload } from '@/shared/api'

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
