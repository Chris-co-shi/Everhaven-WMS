import { computed, shallowRef } from 'vue'
import { apiRequest, type Payload } from '@/shared/api'
import { loadPreferredLocale, useLocale } from '@/shared/i18n'
import { applyPreferredTheme } from '@/shared/styles'

export type PreferenceView = Payload<'get', '/system/preferences/me'>
export type PreferenceValues = PreferenceView['effective']
const active = shallowRef<PreferenceValues>()
export const personalPreferencesQuery = {
  queryKey: ['preferences', 'me'],
  queryFn: ({ signal }: { signal: AbortSignal }) =>
    apiRequest('get', '/system/preferences/me', { signal }),
}

export async function applyPreferences(
  settings: PreferenceValues,
  signal: AbortSignal,
  changedFields: ReadonlySet<keyof PreferenceValues> = new Set(),
) {
  signal.throwIfAborted()
  await loadPreferredLocale(settings.locale ?? undefined, changedFields.has('locale'))
  signal.throwIfAborted()
  active.value = settings
  if (settings.theme) applyPreferredTheme(settings.theme, changedFields.has('theme'))
  document.documentElement.dataset.density = settings.density ?? 'comfortable'
}

export function clearPreferences() {
  active.value = undefined
  delete document.documentElement.dataset.density
}

export const defaultPageSize = computed(() => active.value?.defaultPageSize ?? 20)

function locale() {
  return useLocale().locale.value
}

export function formatInstantDate(isoInstant: string) {
  const style = active.value?.dateFormat
  return new Intl.DateTimeFormat(locale(), {
    timeZone: active.value?.timeZone ?? 'UTC',
    dateStyle: style === 'short' || style === 'long' ? style : 'medium',
  }).format(new Date(isoInstant))
}

export function formatInstantTime(isoInstant: string) {
  const cycle = active.value?.timeFormat
  return new Intl.DateTimeFormat(locale(), {
    timeZone: active.value?.timeZone ?? 'UTC',
    timeStyle: 'short',
    hourCycle: cycle === 'h12' || cycle === 'h23' ? cycle : undefined,
  }).format(new Date(isoInstant))
}

function isDecimal(value: string): value is Intl.StringNumericLiteral {
  return /^-?\d+(?:\.\d+)?$/.test(value)
}

export function formatDecimal(value: string) {
  const scale = value.split('.')[1]?.length ?? 0
  if (!isDecimal(value) || scale > 100) return value
  // Intl 直接处理十进制字符串，保留大整数与小数精度。
  return new Intl.NumberFormat(locale(), {
    useGrouping: active.value?.numberFormat !== 'ungrouped',
    minimumFractionDigits: scale,
    maximumFractionDigits: scale,
  }).format(value)
}
