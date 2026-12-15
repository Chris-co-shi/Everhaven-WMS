import type { Payload } from '@/shared/api'

export type RolePermission = Payload<'get', '/auth/admin/permissions'>[number]

const modules = [
  { key: 'accounts', prefixes: ['auth:'] },
  { key: 'settings', prefixes: ['i18n:', 'system:'] },
  { key: 'masterdata', prefixes: ['masterdata:', 'page:masterdata:'] },
  { key: 'inventory', prefixes: ['inventory:'] },
] as const

const objects: Record<string, string> = {
  'auth:user': 'navigation.users',
  'auth:role': 'navigation.roles',
  'i18n:locale': 'navigation.languages',
  'i18n:message': 'navigation.messages',
  'i18n:translation': 'system.messages.translations',
  'masterdata:uom-category': 'masterdata.uom.categories',
  'masterdata:uom-categories': 'masterdata.uom.categories',
  'masterdata:units': 'masterdata.uom.units',
  'page:masterdata': 'masterdata.uom.catalog',
  'system:preferences': 'navigation.preferences-defaults',
}

// 此处只补充显示和检索信息。可否分配及实际授权效果由服务端判断。
export function permissionDisplay(code: string) {
  const module = modules.find(({ prefixes }) => prefixes.some((prefix) => code.startsWith(prefix)))
  const object = code.split(':').slice(0, 2).join(':')
  return {
    module: module?.key ?? 'other',
    object: objects[object],
    description:
      code === 'masterdata:uom-category:write' ? 'system.role.permission.uomdetail' : undefined,
  }
}
