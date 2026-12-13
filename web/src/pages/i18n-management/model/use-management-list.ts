import { useQuery } from '@tanstack/vue-query'
import { computed, ref, watch, type Ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { requestFeedback } from '@/shared/api'
import { useAuthSessionStore } from '@/shared/auth'
import { defaultPageSize } from '@/shared/preferences'
import type { DirectoryQuery } from '../api/management'

/** 以查询参数和会话版本隔离服务端分页结果。 */
export function useManagementList<T>(
  directory: 'locales' | 'messages',
  read: (
    query: DirectoryQuery,
    signal: AbortSignal,
  ) => Promise<{ records: T[]; totalPages: number; total: number }>,
  filter?: Ref<NonNullable<DirectoryQuery['params']>>,
) {
  const session = useAuthSessionStore()
  const route = useRoute()
  const router = useRouter()
  const keyword = computed(() => (typeof route.query.q === 'string' ? route.query.q.trim() : ''))
  const search = ref(keyword.value)
  watch(keyword, (value) => {
    search.value = value
  })
  watch(search, (value, _, onCleanup) => {
    if (value.trim() === keyword.value) return
    const apply = () => {
      void router.replace({ query: { ...route.query, q: value.trim() || undefined } })
    }
    if (!value.trim()) {
      apply()
      return
    }
    const timer = setTimeout(apply, 250)
    onCleanup(() => clearTimeout(timer))
  })
  const page = ref(1)
  watch([keyword, defaultPageSize, () => filter?.value], () => (page.value = 1), { flush: 'sync' })

  const query = useQuery({
    queryKey: computed(
      () =>
        [
          'i18n-management',
          directory,
          session.generation,
          {
            params: { ...filter?.value, keyword: keyword.value },
            pageNo: page.value,
            pageSize: defaultPageSize.value,
          },
        ] as const,
    ),
    queryFn: ({ queryKey, signal }) => read(queryKey[3], signal),
  })
  const total = computed(() => query.data.value?.total)
  const visible = computed(() => query.data.value?.records ?? [])
  const pages = computed(() => Math.max(1, query.data.value?.totalPages ?? page.value))
  watch(query.data, (result) => {
    if (result && page.value > pages.value) page.value = pages.value
  })

  const error = computed(() => (query.isError.value ? requestFeedback(query.error.value) : ''))
  async function reload() {
    const result = await query.refetch()
    return result.isSuccess
  }
  return { visible, total, loading: query.isFetching, error, search, keyword, page, pages, reload }
}
