<script setup lang="ts">
import { computed, defineAsyncComponent, onScopeDispose, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useWindowSize } from '@vueuse/core'
import { useQuery } from '@tanstack/vue-query'
import { ArrowDown, ArrowUp, ArrowUpDown } from '@lucide/vue'
import { requestFeedback } from '@/shared/api'
import { useAuthSessionStore } from '@/shared/auth'
import { useLocale } from '@/shared/i18n'
import { defaultPageSize, formatDecimal } from '@/shared/preferences'
import { EverHavenButton, EverHavenReferenceSelect } from '@/shared/ui'
import { EverHavenDataTable, VxeColumn, VxeTable } from '@/shared/ui/data-table'
import { EverHavenCrudSearch, EverHavenManagementHeader } from '@/shared/ui/management'
import { categories, type Category, type SortField } from './api'
import CategoryEditor from './CategoryEditor.vue'

const session = useAuthSessionStore()
const { t } = useLocale()
const canWrite = computed(() => session.can('masterdata:uom-category:write'))
const page = ref(1)
const search = ref('')
const keyword = ref('')
const sort = ref<{ field: SortField; descending: boolean }>()
const editor = ref<{ record?: Category; deleting: boolean; trigger?: HTMLElement }>()
const notice = ref('')
const opening = ref(false)
const scope = new AbortController()
let debounce: ReturnType<typeof setTimeout> | undefined
const route = useRoute()
const router = useRouter()
const reference = computed({
  get: () =>
    typeof route.query.category === 'string' && /^\d{1,19}$/.test(route.query.category)
      ? route.query.category
      : '',
  set: (id: string) => {
    void router.replace({ query: { ...route.query, category: id || undefined } })
  },
})
const { height } = useWindowSize()
const tableHeight = computed(() => Math.max(200, height.value - 320))
const GridCheck = import.meta.env.DEV
  ? defineAsyncComponent(() => import('./EditableGridCheck.vue'))
  : undefined

watch(search, (value) => {
  clearTimeout(debounce)
  debounce = setTimeout(() => {
    page.value = 1
    keyword.value = value.trim()
  }, 250)
})
watch(
  defaultPageSize,
  () => {
    page.value = 1
  },
  { flush: 'sync' },
)
onScopeDispose(() => {
  clearTimeout(debounce)
  scope.abort()
})

const query = useQuery({
  queryKey: computed(
    () =>
      [
        'uom-categories',
        session.generation,
        {
          pageNo: page.value,
          pageSize: defaultPageSize.value,
          params: {
            keyword: keyword.value,
            sortBy: sort.value?.field,
            descending: sort.value?.descending,
          },
        },
      ] as const,
  ),
  queryFn: ({ queryKey, signal }) => categories.page(queryKey[2], signal),
})
const rows = computed(() => query.data.value?.records ?? [])
const pages = computed(() => Math.max(1, query.data.value?.totalPages ?? page.value))
watch(query.data, (data) => {
  if (data && page.value > Math.max(1, data.totalPages)) page.value = Math.max(1, data.totalPages)
})

const columns = [
  { field: 'code', key: 'uom.category.code', sort: 'CODE', width: '24%', minWidth: 144 },
  { field: 'name', key: 'uom.category.name', sort: 'NAME', width: undefined, minWidth: 180 },
  { field: 'revision', key: 'common.version', sort: 'REVISION', width: 130, minWidth: 96 },
] as const

function sortColumn(field: SortField) {
  page.value = 1
  const current = sort.value
  sort.value =
    current?.field !== field
      ? { field, descending: false }
      : current.descending
        ? undefined
        : { field, descending: true }
}

function sortLabel(field: SortField) {
  if (sort.value?.field !== field) return t('common.sortAscending')
  return t(sort.value.descending ? 'common.clearSort' : 'common.sortDescending')
}

async function searchReferences(value: string, pageNo: number, signal: AbortSignal) {
  return categories.page(
    { pageNo, pageSize: defaultPageSize.value, params: { keyword: value, sortBy: 'CODE' } },
    signal,
  )
}

async function open(event: MouseEvent, id?: string, deleting = false) {
  if (!canWrite.value || opening.value) return
  const trigger = event.currentTarget instanceof HTMLElement ? event.currentTarget : undefined
  notice.value = ''
  opening.value = true
  try {
    const record = id ? await categories.get(id, scope.signal) : undefined
    if (!scope.signal.aborted) editor.value = { record, deleting, trigger }
  } catch (error) {
    if (!scope.signal.aborted) notice.value = requestFeedback(error)
  } finally {
    opening.value = false
  }
}

async function close(refresh: boolean) {
  editor.value = undefined
  if (refresh) await query.refetch()
}

async function saved(deleted: boolean) {
  if (deleted && reference.value === editor.value?.record?.id) reference.value = ''
  notice.value = t(deleted ? 'common.deleted' : 'common.saved')
  await close(true)
}
</script>

<template>
  <section aria-labelledby="category-title" class="grid min-w-0 gap-(--everhaven-form-gap)">
    <EverHavenManagementHeader title-id="category-title" :title="t('navigation.uom-categories')">
      <template #actions>
        <EverHavenButton v-if="canWrite" :disabled="opening" @click="open($event)">
          {{ t('common.create') }}
        </EverHavenButton>
      </template>
    </EverHavenManagementHeader>
    <EverHavenDataTable
      v-model="page"
      :loading="query.isFetching.value"
      :pages="pages"
      :empty="!rows.length"
      :filtered="!!keyword"
      :error="query.error.value ? requestFeedback(query.error.value) : undefined"
      @retry="query.refetch()"
    >
      <template #toolbar>
        <EverHavenCrudSearch v-model="search" :label="t('uom.category.search')" />
        <div v-if="canWrite" class="flex min-w-0 flex-wrap items-start gap-2">
          <div class="w-64 max-w-full">
            <EverHavenReferenceSelect
              v-model="reference"
              :label="t('uom.category.find')"
              :scope-key="session.generation"
              :search="searchReferences"
              :resolve="categories.get"
              :disabled="opening"
            />
          </div>
          <EverHavenButton
            variant="outline"
            :disabled="!reference || opening"
            @click="open($event, reference)"
          >
            {{ t('common.edit') }}
          </EverHavenButton>
        </div>
        <EverHavenButton
          variant="outline"
          :disabled="query.isFetching.value"
          @click="query.refetch()"
        >
          {{ t('common.refresh') }}
        </EverHavenButton>
      </template>
      <VxeTable
        :data="query.isError.value ? [] : rows"
        :row-config="{ keyField: 'id', useKey: true, isHover: true }"
        show-overflow="title"
        :max-height="tableHeight"
        :empty-text="' '"
      >
        <VxeColumn
          v-for="column in columns"
          :key="column.field"
          :field="column.field"
          :title="t(column.key)"
          :width="column.width"
          :min-width="column.minWidth"
          :align="column.field === 'revision' ? 'right' : 'left'"
        >
          <template #header>
            <button
              type="button"
              class="inline-flex max-w-full items-center gap-1 py-1"
              :aria-label="t(column.key) + ' · ' + sortLabel(column.sort)"
              :aria-pressed="sort?.field === column.sort"
              @click="sortColumn(column.sort)"
            >
              <span class="truncate">{{ t(column.key) }}</span>
              <component
                :is="
                  sort?.field !== column.sort ? ArrowUpDown : sort.descending ? ArrowDown : ArrowUp
                "
                class="shrink-0"
                :size="14"
                aria-hidden="true"
              />
            </button>
          </template>
          <template #default="{ row }">
            {{
              column.field === 'revision' ? formatDecimal(String(row.revision)) : row[column.field]
            }}
          </template>
        </VxeColumn>
        <VxeColumn v-if="canWrite" :title="t('common.actions')" width="215">
          <template #default="{ row }">
            <div class="category-row-actions flex gap-1">
              <EverHavenButton variant="ghost" :disabled="opening" @click="open($event, row.id)">{{
                t('common.edit')
              }}</EverHavenButton>
              <EverHavenButton
                variant="ghost"
                :disabled="opening"
                @click="open($event, row.id, true)"
                >{{ t('common.delete') }}</EverHavenButton
              >
            </div>
          </template>
        </VxeColumn>
      </VxeTable>
    </EverHavenDataTable>
    <p v-if="notice" role="status">{{ notice }}</p>
    <CategoryEditor v-if="editor" v-bind="editor" @close="close" @saved="saved" />
    <GridCheck v-if="GridCheck && route.query.gridCheck === '1'" />
  </section>
</template>

<style scoped>
.category-row-actions :deep(.everhaven-ui-button:focus-visible) {
  /* Vxe 的单行单元格会裁剪外侧轮廓，焦点环画在按钮内侧。 */
  outline-offset: calc(-1 * var(--everhaven-focus-ring-width));
}
</style>
