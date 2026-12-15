<script setup lang="ts">
import { EverHavenSuccessToast } from '@/shared/ui/management'
import { computed, defineAsyncComponent, onScopeDispose, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useWindowSize } from '@vueuse/core'
import { useQuery } from '@tanstack/vue-query'
import { ArrowDown, ArrowUp, ArrowUpDown, Plus, RefreshCw } from '@lucide/vue'
import { requestFeedback } from '@/shared/api'
import { useAuthSessionStore } from '@/shared/auth'
import { useLocale } from '@/shared/i18n'
import { defaultPageSize } from '@/shared/preferences'
import { EverHavenButton, EverHavenReferenceSelect, EverHavenSelect } from '@/shared/ui'
import { EverHavenDataTable, VxeColumn, VxeTable } from '@/shared/ui/data-table'
import {
  EverHavenCrudSearch,
  EverHavenManagementHeader,
  useListQuery,
} from '@/shared/ui/management'
import { categories, type Category, type SortField } from './api'
import CatalogObjectTools from './CatalogObjectTools.vue'
import CategoryEditor from './CategoryEditor.vue'

const session = useAuthSessionStore()
const { t } = useLocale()
const canWrite = computed(() => session.can('masterdata:uom-categories:write'))
const { search, keyword, page } = useListQuery()
const sort = ref<{ field: SortField; descending: boolean }>()
const editor = ref<{ record?: Category; trigger?: HTMLElement }>()
const state = ref<Category['status']>()
const states = computed(() => [
  { label: t('masterdata.uom.status'), value: '' },
  ...(['ENABLED', 'DISABLED', 'VOID'] as const).map((value) => ({
    label: t('masterdata.uom.' + value.toLowerCase()),
    value,
  })),
])
function filterState(value: string) {
  state.value = value === 'ENABLED' || value === 'DISABLED' || value === 'VOID' ? value : undefined
  page.value = 1
}
const notice = ref('')
const success = ref('')
const opening = ref(false)
const scope = new AbortController()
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
const tableHeight = computed(() => Math.max(200, height.value - 280))
const GridCheck = import.meta.env.DEV
  ? defineAsyncComponent(() => import('./EditableGridCheck.vue'))
  : undefined

watch(
  defaultPageSize,
  () => {
    page.value = 1
  },
  { flush: 'sync' },
)
onScopeDispose(() => {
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
            status: state.value,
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

async function open(event: MouseEvent, id?: string) {
  if (!canWrite.value || opening.value) return
  const trigger = event.currentTarget instanceof HTMLElement ? event.currentTarget : undefined
  success.value = ''
  notice.value = ''
  opening.value = true
  try {
    const record = id ? await categories.get(id, scope.signal) : undefined
    if (!scope.signal.aborted) editor.value = { record, trigger }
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

async function saved(code: string) {
  success.value = t('ux.write.savedObject', [code])
  await close(true)
}
</script>

<template>
  <section
    aria-labelledby="category-title"
    class="category-page grid min-w-0 gap-(--everhaven-form-gap)"
  >
    <EverHavenManagementHeader title-id="category-title" :title="t('navigation.uom-categories')">
      <template #actions>
        <EverHavenButton v-if="canWrite" :disabled="opening" @click="open($event)">
          <Plus :size="16" aria-hidden="true" />
          {{ t('common.create') }}
        </EverHavenButton>
      </template>
    </EverHavenManagementHeader>
    <EverHavenDataTable
      v-model="page"
      :loading="query.isFetching.value"
      :pages="pages"
      :total="query.data.value?.total"
      :empty="!rows.length"
      :filtered="!!keyword"
      :error="query.error.value ? requestFeedback(query.error.value) : undefined"
      @retry="query.refetch()"
    >
      <template #toolbar>
        <EverHavenCrudSearch v-model="search" :label="t('uom.category.search')" />
        <EverHavenSelect
          :model-value="state"
          :options="states"
          :placeholder="t('masterdata.uom.status')"
          @update:model-value="filterState"
        />
        <div v-if="canWrite" class="category-reference">
          <div class="category-reference__field">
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
          class="category-refresh"
          variant="outline"
          :disabled="query.isFetching.value"
          @click="query.refetch()"
        >
          <RefreshCw :size="14" aria-hidden="true" />
          {{ t('common.refresh') }}
        </EverHavenButton>
      </template>
      <VxeTable
        :data="query.isError.value ? [] : rows"
        :row-config="{ keyField: 'id', useKey: true, isHover: true }"
        show-overflow="title"
        :max-height="tableHeight"
        :border="'none'"
        :empty-text="' '"
      >
        <VxeColumn
          v-for="column in columns"
          :key="column.field"
          :field="column.field"
          :title="t(column.key)"
          :width="column.width"
          :min-width="column.minWidth"
        >
          <template #header>
            <button
              type="button"
              class="category-sort"
              :aria-label="t(column.key) + ' · ' + sortLabel(column.sort)"
              :aria-pressed="sort?.field === column.sort"
              @click="sortColumn(column.sort)"
            >
              <span>{{ t(column.key) }}</span>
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
            <span
              class="everhaven-table-text"
              tabindex="0"
              :class="{ 'category-code': column.field === 'code' }"
              >{{ row[column.field] }}</span
            >
          </template>
        </VxeColumn>
        <VxeColumn :title="t('masterdata.uom.status')" min-width="100">
          <template #default="{ row }">{{
            t('masterdata.uom.' + row.status.toLowerCase())
          }}</template>
        </VxeColumn>
        <VxeColumn :title="t('common.actions')" min-width="230">
          <template #default="{ row }">
            <div class="category-row-actions">
              <EverHavenButton
                v-if="canWrite && row.status !== 'VOID'"
                variant="ghost"
                :disabled="opening"
                @click="open($event, row.id)"
                >{{ t('common.edit') }}</EverHavenButton
              >
              <CatalogObjectTools kind="category" :record="row" @changed="query.refetch()" />
            </div>
          </template>
        </VxeColumn>
      </VxeTable>
    </EverHavenDataTable>
    <p v-if="notice" role="alert">{{ notice }}</p>
    <EverHavenSuccessToast :message="success" />
    <CategoryEditor v-if="editor" v-bind="editor" @close="close" @saved="saved" />
    <GridCheck v-if="GridCheck && route.query.gridCheck === '1'" />
  </section>
</template>

<style scoped>
.category-page :deep(.everhaven-management-header) {
  padding-block: 0;
  align-items: center;
}

.category-reference,
.category-row-actions {
  display: flex;
  flex-wrap: wrap;
  gap: var(--everhaven-space-2);
}

.category-reference {
  min-width: 0;
  flex: 1 1 auto;
}

.category-reference__field {
  width: 17rem;
  max-width: 100%;
}

.category-refresh {
  margin-inline-start: auto;
}

.category-sort {
  display: inline-flex;
  min-height: var(--everhaven-control-height-default);
  align-items: center;
  gap: var(--everhaven-space-2);
  border-radius: var(--everhaven-radius-control);
  cursor: pointer;
}

.category-sort:hover,
.category-sort[aria-pressed='true'] {
  color: var(--everhaven-color-brand);
  background: var(--everhaven-color-bg-selected);
}

.category-sort:focus-visible {
  outline-offset: 0;
}

.category-page :deep(.vxe-table) {
  --vxe-ui-table-cell-padding-default: 0 var(--everhaven-list-inline-gutter);
}

.category-page :deep(.vxe-body--column) {
  box-shadow: inset 0 -1px var(--everhaven-color-border);
}

.category-code {
  font-family: var(--everhaven-font-family-mono);
  font-variant-numeric: tabular-nums;
}

.category-row-actions {
  flex-wrap: nowrap;
  gap: var(--everhaven-space-1);
}

.category-row-actions :deep(.everhaven-ui-button) {
  padding-inline: var(--everhaven-space-2);
}

.category-row-actions :deep(.category-delete) {
  color: var(--everhaven-color-text-secondary);
}

.category-row-actions :deep(.category-delete:not(:disabled):hover) {
  color: var(--everhaven-color-danger);
  background: color-mix(in srgb, var(--everhaven-color-danger) 10%, transparent);
}

.category-row-actions :deep(.everhaven-ui-button:focus-visible) {
  /* Vxe 的单行单元格会裁剪外侧轮廓，焦点环画在按钮内侧。 */
  outline-offset: calc(-1 * var(--everhaven-focus-ring-width));
}
</style>
