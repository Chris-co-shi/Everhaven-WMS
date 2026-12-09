import { onBeforeUnmount, ref, shallowRef } from 'vue'
import { requestFeedback } from '@/shared/api'
import { setLocaleCatalog } from '@/shared/i18n'
import { localeApi, type LocaleRecord } from '../api/management'

/** 语言选择器需要完整的小型目录，独立于管理表格的过滤和分页。 */
export function useLocaleOptions() {
  const locales = shallowRef<LocaleRecord[]>([])
  const localeError = ref('')
  let controller: AbortController | undefined
  async function loadLocales() {
    controller?.abort()
    const request = new AbortController()
    controller = request
    localeError.value = ''
    try {
      const result = await localeApi.list(request.signal)
      if (request.signal.aborted) return
      locales.value = result
      setLocaleCatalog(result)
    } catch (cause) {
      if (!request.signal.aborted) localeError.value = requestFeedback(cause)
    }
  }
  onBeforeUnmount(() => controller?.abort())
  return { locales, localeError, loadLocales }
}
