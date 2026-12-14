import { computed, onScopeDispose, ref, watch } from 'vue'
import { useRoute, useRouter, type LocationQueryRaw } from 'vue-router'

/** 筛选与页码保存在当前列表的历史项中，侧栏链接可从干净的地址进入。 */
export function useListQuery() {
  const route = useRoute()
  const router = useRouter()
  const routeName = route.name
  const keyword = computed(() => filterValue('q').trim())
  const draft = ref(keyword.value)
  let timer: ReturnType<typeof setTimeout> | undefined

  function filterValue(name: string) {
    const value = route.query[name]
    return typeof value === 'string' ? value : ''
  }

  function replace(query: LocationQueryRaw) {
    if (route.name === routeName) void router.replace({ name: routeName, query })
  }

  function apply(patch: LocationQueryRaw = {}) {
    clearTimeout(timer)
    replace({ ...route.query, q: draft.value.trim() || undefined, page: undefined, ...patch })
  }

  const search = computed({
    get: () => draft.value,
    set: (value: string) => {
      draft.value = value
      clearTimeout(timer)
      if (!value.trim()) apply()
      else timer = setTimeout(() => apply(), 250)
    },
  })

  function reset(patch: LocationQueryRaw = {}) {
    draft.value = ''
    apply(patch)
  }

  const page = computed({
    get: () => {
      const value = Number(filterValue('page'))
      return Number.isSafeInteger(value) && value > 0 && value <= 2147483647 ? value : 1
    },
    set: (value: number) =>
      replace({ ...route.query, page: value > 1 ? String(value) : undefined }),
  })

  watch(keyword, (value) => {
    clearTimeout(timer)
    if (value !== draft.value.trim()) draft.value = value
  })
  onScopeDispose(() => clearTimeout(timer))

  return { search, keyword, page, filterValue, apply, reset }
}
