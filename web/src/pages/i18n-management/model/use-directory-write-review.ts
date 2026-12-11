import { ref, shallowRef } from 'vue'
import { ApiError, requestFeedback } from '@/shared/api'

/** 语言与消息共用重读状态，版本仅在用户确认后由页面采纳。 */
export function useDirectoryWriteReview<T>() {
  const latest = shallowRef<T>()
  const stale = ref(false)
  const checking = ref(false)
  const readError = ref('')

  function reset() {
    latest.value = undefined
    stale.value = false
    readError.value = ''
  }

  function reject(cause: unknown) {
    reset()
    stale.value =
      cause instanceof ApiError &&
      ['LOCALE_STALE', 'framework.i18n.stale_version', 'DATA_VERSION_CONFLICT'].includes(cause.code)
  }

  async function read(load: () => Promise<T>) {
    if (checking.value) return
    checking.value = true
    latest.value = undefined
    readError.value = ''
    try {
      latest.value = await load()
    } catch (cause) {
      readError.value = requestFeedback(cause)
    } finally {
      checking.value = false
    }
  }

  return { latest, stale, checking, readError, reset, reject, read }
}
