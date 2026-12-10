import { defaultPageSize } from '@/shared/preferences'
import { onBeforeUnmount, ref, shallowRef, watch } from 'vue'
import { requestFeedback } from '@/shared/api'
import type { DirectoryQuery } from '../api/management'

/** 后端返回当前页及总页数，取消已过时的筛选和翻页请求。 */
export function useManagementList<T>(
  read: (
    query: DirectoryQuery,
    signal: AbortSignal,
  ) => Promise<{ records: T[]; totalPages: number }>,
) {
  const visible = shallowRef<T[]>([])
  const loading = ref(false)
  const error = ref('')
  const search = ref('')
  const page = ref(1)
  const pages = ref(1)
  let controller: AbortController | undefined

  watch(
    search,
    () => {
      page.value = 1
    },
    { flush: 'sync' },
  )
  watch([search, page], () => void reload())

  async function reload(): Promise<boolean> {
    controller?.abort()
    const request = new AbortController()
    controller = request
    loading.value = true
    error.value = ''
    try {
      const result = await read(
        {
          params: { keyword: search.value.trim() },
          pageNo: page.value,
          pageSize: defaultPageSize.value,
        },
        request.signal,
      )
      if (request.signal.aborted) return false
      pages.value = Math.max(1, result.totalPages)
      if (page.value > pages.value) {
        visible.value = []
        page.value = pages.value
      } else {
        visible.value = result.records
      }
      return true
    } catch (cause) {
      if (request.signal.aborted) return false
      visible.value = []
      error.value = requestFeedback(cause)
      return false
    } finally {
      if (controller === request) loading.value = false
    }
  }

  onBeforeUnmount(() => controller?.abort())
  return { visible, loading, error, search, page, pages, reload }
}
