import { defineStore, storeToRefs } from 'pinia'
import { readonly } from 'vue'
import { createI18n } from 'vue-i18n'
import { messages } from './messages'

export interface SupportedLocaleInfo {
  localeCode: string
  displayName: string
  nativeName: string
  enabled: boolean
  defaultLocale: boolean
  sortOrder: number
}

const storageKey = 'everhaven-wms.locale.preference'
const builtInLocales: SupportedLocaleInfo[] = [
  {
    localeCode: 'zh-CN',
    displayName: 'Chinese',
    nativeName: '简体中文',
    enabled: true,
    defaultLocale: true,
    sortOrder: 0,
  },
  {
    localeCode: 'en-US',
    displayName: 'English',
    nativeName: 'English',
    enabled: true,
    defaultLocale: false,
    sortOrder: 1,
  },
]

export const i18n = createI18n({
  legacy: false,
  locale: 'zh-CN',
  fallbackLocale: false,
  flatJson: true,
  missingWarn: false,
  fallbackWarn: false,
  messages,
})

const useLocaleStore = defineStore('wms-locale', {
  state: () => ({
    currentLocale: 'zh-CN',
    supportedLocales: builtInLocales,
  }),
})

function resolveUiLocale(code: string): 'zh-CN' | 'en-US' {
  return code.toLowerCase().split('-')[0] === 'zh' ? 'zh-CN' : 'en-US'
}

function preferredLocale(catalog: readonly SupportedLocaleInfo[]): string {
  let stored: string | null = null
  try {
    stored = window.localStorage.getItem(storageKey)
  } catch {
    // 隐私模式仍可使用默认语言。
  }
  const enabled = catalog.filter((item) => item.enabled)
  return (
    enabled.find((item) => item.localeCode.toLowerCase() === stored?.toLowerCase())?.localeCode ??
    enabled.find((item) => item.defaultLocale)?.localeCode ??
    enabled[0]?.localeCode ??
    'zh-CN'
  )
}

function applyLocale(code: string) {
  useLocaleStore().currentLocale = code
  const uiLocale = resolveUiLocale(code)
  i18n.global.locale.value = uiLocale
  document.documentElement.lang = uiLocale
  document.documentElement.dataset.locale = code
}

export function setLocaleCatalog(catalog: SupportedLocaleInfo[]) {
  const store = useLocaleStore()
  store.supportedLocales = catalog.some((locale) => locale.enabled) ? catalog : builtInLocales
  applyLocale(preferredLocale(store.supportedLocales))
}

export function initializeLocale() {
  setLocaleCatalog(builtInLocales)
}

export function setLocale(code: string) {
  if (!useLocaleStore().supportedLocales.some((item) => item.enabled && item.localeCode === code))
    return
  applyLocale(code)
  try {
    window.localStorage.setItem(storageKey, code)
  } catch {
    // 浏览器不允许持久化时，本次切换仍然生效。
  }
}

export function translate(key: string, args: (string | number)[] = []): string {
  return i18n.global.t(key.toLowerCase(), args)
}

/** 保留 MOM 的 Owner 调用方式。当前 WMS 的组件文案属于 System。 */
function translateForOwner(
  owner: 'system',
  key: string,
  params: Readonly<Record<string, string | number>> = {},
): string {
  return owner === 'system' ? translate(key, Object.values(params)) : key
}

export function useLocale() {
  const { currentLocale, supportedLocales } = storeToRefs(useLocaleStore())
  return {
    locale: readonly(currentLocale),
    supportedLocales: readonly(supportedLocales),
    setLocale,
    t: translate,
    tForOwner: translateForOwner,
  }
}
