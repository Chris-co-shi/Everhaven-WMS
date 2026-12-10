import { computed, ref, shallowRef } from 'vue'
import { createI18n, type MessageContext } from 'vue-i18n'
import type { Payload } from '../api/contract'
import { apiRequest, publicResource } from '../api/client'
import { emergencyLocale, emergencyMessages } from './emergency-messages'

export type SupportedLocaleInfo = Payload<'get', '/i18n/runtime/locales'>[number]
type Bundle = Payload<'get', '/i18n/runtime/bundle'>
type Scope = 'bootstrap' | 'application'
const storageKey = 'everhaven-wms.locale.preference'

export const i18n = createI18n({
  legacy: false,
  locale: 'zh-CN',
  fallbackLocale: false,
  missingWarn: false,
  fallbackWarn: false,
  messageResolver: (dict, key) => {
    const entry =
      typeof dict === 'object' && dict ? Object.getOwnPropertyDescriptor(dict, key) : undefined
    return typeof entry?.value === 'function' ? entry.value : null
  },
})

const catalog = shallowRef<SupportedLocaleInfo[]>([])
const switchingError = ref('')
const packets = new Map<string, { tag: string; bundle: Bundle }>()
let context = new AbortController()
let pending: AbortController | undefined
let scope: Scope = 'bootstrap'
let requested: string | undefined
let revision = 0
let temporaryLanguage: string | undefined

export function startupLanguage() {
  try {
    const stored = localStorage.getItem(storageKey)
    return catalog.value.find((language) => language.localeCode === stored)?.localeCode
  } catch {
    return undefined
  }
}

export function resetLocaleResources(next: Scope) {
  context.abort()
  context = new AbortController()
  scope = next
  requested = undefined
  temporaryLanguage = undefined
  packets.clear()
  switchingError.value = ''
  for (const code of i18n.global.availableLocales) i18n.global.setLocaleMessage(code, {})
}

export async function refreshLocaleCatalog(signal = context.signal) {
  const languages = await publicResource('/i18n/runtime/locales', { signal })
  signal.throwIfAborted()
  catalog.value = languages
}

/** Bundle 使用 Framework 的数字位置语法，其他字符按普通文本显示。 */
function message(template: string) {
  return (ctx: MessageContext<string>) =>
    template.replace(/\{([0-9]+)\}/g, (literal, index: string) => {
      const value: unknown = ctx.list(Number(index))
      return typeof value === 'string' || typeof value === 'number' ? String(value) : literal
    })
}

export async function loadLocale(code = requested, refresh = false) {
  revision++
  pending?.abort()
  const controller = new AbortController()
  pending = controller
  const signal = AbortSignal.any([context.signal, controller.signal])
  const key = `${scope}:${code ?? ''}`
  const cached = packets.get(key)
  let newTag: string | undefined
  const options = {
    signal,
    params: code ? { locale: code } : {},
    headers: cached ? { 'If-None-Match': cached.tag } : undefined,
    onETag: (tag: string) => {
      newTag = tag
    },
    onNotModified: cached ? () => cached.bundle : undefined,
  }
  try {
    const bundle =
      scope === 'application'
        ? await apiRequest('get', '/i18n/runtime/bundle', options)
        : await publicResource('/i18n/runtime/bootstrap', options)
    signal.throwIfAborted()
    if (newTag) packets.set(key, { tag: newTag, bundle })
    i18n.global.setLocaleMessage(
      bundle.effectiveLocale,
      Object.fromEntries(
        Object.entries(bundle.messages).map(([key, text]) => [key, message(text)]),
      ),
    )
    i18n.global.locale.value = bundle.effectiveLocale
    document.documentElement.lang = bundle.effectiveLocale
    document.documentElement.dataset.locale = bundle.effectiveLocale
    requested = code
    switchingError.value = ''
  } catch (error) {
    if (!signal.aborted && refresh) {
      switchingError.value = emergencyMessages[emergencyLocale(true)].switchingFailed
    }
    throw error
  } finally {
    if (pending === controller) pending = undefined
  }
}

export function loadPreferredLocale(code: string | undefined, clearTemporary = false) {
  if (clearTemporary) temporaryLanguage = undefined
  return loadLocale(temporaryLanguage ?? code)
}

async function setLocale(code: string) {
  if (!catalog.value.some((item) => item.localeCode === code)) return
  try {
    await loadLocale(code, true)
  } catch {
    return
  }
  if (scope === 'application') temporaryLanguage = code
  else {
    try {
      localStorage.setItem(storageKey, code)
    } catch {
      // 本次切换已生效。
    }
  }
}

export async function refreshLocaleResources() {
  const signal = context.signal
  const startingRevision = revision
  try {
    await refreshLocaleCatalog(signal)
    if (!pending && revision === startingRevision) await loadLocale(requested, true)
  } catch {
    if (!signal.aborted)
      switchingError.value = emergencyMessages[emergencyLocale(true)].switchingFailed
  }
}

export function translate(key: string, args: (string | number)[] = []): string {
  return i18n.global.t(
    key.toLowerCase(),
    args.map((value) =>
      typeof value === 'number'
        ? new Intl.NumberFormat(i18n.global.locale.value).format(value)
        : value,
    ),
  )
}

function translateForOwner(
  owner: 'system',
  key: string,
  params: Readonly<Record<string, string | number>> = {},
): string {
  return owner === 'system' ? translate(key, Object.values(params)) : key
}

export function useLocale() {
  return {
    locale: computed(() => i18n.global.locale.value),
    supportedLocales: computed(() => catalog.value),
    switchingError: computed(() => switchingError.value),
    setLocale,
    t: translate,
    tForOwner: translateForOwner,
  }
}
