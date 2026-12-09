import { computed, onBeforeUnmount, ref, watch, type Ref } from 'vue'
import { requestFeedback } from '@/core/http/feedback'

/** 沿用 MOM 列表读取生命周期。Postman 返回全量数组，分页仅作用于已加载数据。 */
export function useManagementList<T>(
  read: (signal: AbortSignal) => Promise<T[]>,
  searchText: (row: T) => string,
) {
  const rows = ref<T[]>([]) as Ref<T[]>
  const loading = ref(false)
  const error = ref('')
  const search = ref('')
  const page = ref(1)
  const pageSize = 20
  let controller: AbortController | undefined

  const filtered = computed(() =>
    rows.value.filter((row) =>
      searchText(row).toLowerCase().includes(search.value.trim().toLowerCase()),
    ),
  )
  const pages = computed(() => Math.max(1, Math.ceil(filtered.value.length / pageSize)))
  const visible = computed(() =>
    filtered.value.slice((page.value - 1) * pageSize, page.value * pageSize),
  )

  watch(search, () => {
    page.value = 1
  })
  watch(pages, (last) => {
    page.value = Math.min(page.value, last)
  })

  async function reload(): Promise<boolean> {
    controller?.abort()
    const request = new AbortController()
    controller = request
    loading.value = true
    error.value = ''
    try {
      const result = await read(request.signal)
      if (request.signal.aborted) return false
      rows.value = result
      return true
    } catch (cause) {
      if (request.signal.aborted) return false
      rows.value = []
      error.value = requestFeedback(cause)
      return false
    } finally {
      if (controller === request) loading.value = false
    }
  }

  onBeforeUnmount(() => controller?.abort())
  return { rows, visible, loading, error, search, page, pages, reload }
}
