<script setup lang="ts">
import { computed, onScopeDispose, ref, watch } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { requestFeedback } from '@/shared/api'
import { useAuthSessionStore } from '@/shared/auth'
import { useLocale } from '@/shared/i18n'
import { defaultPageSize } from '@/shared/preferences'
import {
  EverHavenButton,
  EverHavenDecimalInput,
  EverHavenReferenceSelect,
  EverHavenSelect,
  type DecimalDraft,
} from '@/shared/ui'
import { EverHavenDataTable, VxeColumn, VxeTable } from '@/shared/ui/data-table'
import { EverHavenCrudSearch, EverHavenSuccessToast, useListQuery } from '@/shared/ui/management'
import { categories, units, type Unit, type Conversion } from './api'
import CatalogObjectTools from './CatalogObjectTools.vue'
import UnitEditor from './UnitEditor.vue'

const session = useAuthSessionStore()
const { t } = useLocale()
const canWrite = computed(() => session.can('masterdata:units:write'))
const canReadCategories = computed(() => session.can('masterdata:uom-categories:read'))
const { search, keyword, page } = useListQuery()
const status = ref<Unit['status']>()
const categoryId = ref('')
const editor = ref<{ unit?: Unit }>()
const notice = ref('')
const source = ref('')
const target = ref('')
const quantity = ref<DecimalDraft>('')
const result = ref<Conversion>()
const checkOk = ref(false)
const problem = ref('')
let preview: AbortController | undefined
function resetPreview() {
  preview?.abort()
  preview = undefined
  result.value = undefined
  checkOk.value = false
  problem.value = ''
}
onScopeDispose(resetPreview)
watch([source, target, quantity], resetPreview, { flush: 'sync' })
watch(
  [status, categoryId, defaultPageSize],
  () => {
    page.value = 1
  },
  { flush: 'sync' },
)

const query = useQuery({
  queryKey: computed(
    () =>
      [
        'uom-units',
        session.generation,
        session.authorizationRevision,
        {
          pageNo: page.value,
          pageSize: defaultPageSize.value,
          params: {
            keyword: keyword.value,
            status: status.value,
            categoryId: categoryId.value || undefined,
          },
        },
      ] as const,
  ),
  queryFn: ({ queryKey, signal }) => units.page(queryKey[3], signal),
})
const rows = computed(() => query.data.value?.records ?? [])
const statuses = computed(() => [
  { label: t('masterdata.uom.status'), value: '' },
  ...(['ENABLED', 'DISABLED', 'VOID'] as const).map((value) => ({
    label: t('masterdata.uom.' + value.toLowerCase()),
    value,
  })),
])
const findCategories = (keyword: string, pageNo: number, signal: AbortSignal) =>
  categories.page({ pageNo, pageSize: 30, params: { keyword } }, signal)
const findUnits = async (keyword: string, pageNo: number, signal: AbortSignal) => {
  const page = await units.page(
    { pageNo, pageSize: 30, params: { keyword, status: 'ENABLED' } },
    signal,
  )
  return {
    ...page,
    records: page.records.map((unit) => ({
      ...unit,
      detail: unit.eligibleForNewUse ? unit.categoryName : t('masterdata.uom.category_inactive'),
    })),
  }
}

function filterStatus(value: string) {
  status.value = value === 'ENABLED' || value === 'DISABLED' || value === 'VOID' ? value : undefined
}

async function calculate(convert: boolean) {
  const amount = quantity.value
  if (typeof amount !== 'string' || !amount) {
    problem.value = t('masterdata.uom.error.quantity_range')
    return
  }
  resetPreview()
  const controller = new AbortController()
  preview = controller
  try {
    if (convert) {
      const response = await units.convert(
        { sourceUnitId: source.value, targetUnitId: target.value, quantity: amount },
        controller.signal,
      )
      if (!controller.signal.aborted) result.value = response
    } else {
      await units.checkQuantity({ sourceUnitId: source.value, quantity: amount }, controller.signal)
      if (!controller.signal.aborted) checkOk.value = true
    }
  } catch (error) {
    if (!controller.signal.aborted) problem.value = requestFeedback(error)
  }
}

async function saved(code: string) {
  editor.value = undefined
  notice.value = t('ux.write.savedObject', [code])
  await query.refetch()
}
</script>

<template>
  <EverHavenDataTable
    v-model="page"
    :loading="query.isFetching.value"
    :pages="Math.max(1, query.data.value?.totalPages ?? page)"
    :total="query.data.value?.total"
    :empty="!rows.length"
    :filtered="!!keyword || !!status || !!categoryId"
    :error="query.error.value ? requestFeedback(query.error.value) : undefined"
    @retry="query.refetch()"
  >
    <template #toolbar>
      <EverHavenCrudSearch v-model="search" :label="t('uom.category.search')" />
      <EverHavenSelect
        :model-value="status"
        :options="statuses"
        :placeholder="t('masterdata.uom.status')"
        @update:model-value="filterStatus"
      />
      <EverHavenReferenceSelect
        v-if="canReadCategories"
        v-model="categoryId"
        :label="t('masterdata.uom.category')"
        :search="findCategories"
        :resolve="categories.get"
      />
      <EverHavenButton v-if="canWrite && canReadCategories" @click="editor = {}">{{
        t('masterdata.uom.create_unit')
      }}</EverHavenButton>
    </template>
    <VxeTable
      :data="query.isError.value ? [] : rows"
      :row-config="{ keyField: 'id', useKey: true }"
      :empty-text="' '"
    >
      <VxeColumn field="code" :title="t('masterdata.uom.unit_code')" min-width="100" />
      <VxeColumn field="name" :title="t('masterdata.uom.unit_name')" min-width="100" />
      <VxeColumn field="categoryName" :title="t('masterdata.uom.category')" min-width="112" />
      <VxeColumn field="symbol" :title="t('masterdata.uom.symbol')" min-width="80" />
      <VxeColumn field="defaultScale" :title="t('masterdata.uom.default_scale')" min-width="110" />
      <VxeColumn :title="t('masterdata.uom.ratio')" min-width="136">
        <template #default="{ row }">
          {{ row.refNum ? row.refNum + '/' + row.refDen : '—' }}
          <span v-if="row.referenceUnit"> · {{ t('masterdata.uom.reference_unit') }}</span>
        </template>
      </VxeColumn>
      <VxeColumn :title="t('masterdata.uom.status')" min-width="130">
        <template #default="{ row }">
          {{ t('masterdata.uom.' + row.status.toLowerCase()) }}
          <span v-if="row.categoryStatus !== 'ENABLED'">
            · {{ t('masterdata.uom.category_inactive') }}</span
          >
        </template>
      </VxeColumn>
      <VxeColumn :title="t('common.actions')" min-width="230">
        <template #default="{ row }">
          <div class="flex flex-wrap gap-1">
            <EverHavenButton
              v-if="canWrite && row.status !== 'VOID'"
              variant="ghost"
              @click="editor = { unit: row }"
              >{{ t('common.edit') }}</EverHavenButton
            >
            <CatalogObjectTools kind="unit" :record="row" @changed="query.refetch()" />
          </div>
        </template>
      </VxeColumn>
    </VxeTable>
  </EverHavenDataTable>
  <form class="grid gap-3 rounded-md border p-4" @submit.prevent="calculate(true)">
    <h2 class="font-semibold">{{ t('masterdata.uom.preview') }}</h2>
    <div class="grid gap-3 md:grid-cols-3">
      <EverHavenReferenceSelect
        v-model="source"
        :label="t('masterdata.uom.source')"
        :search="findUnits"
        :resolve="units.get"
      />
      <EverHavenReferenceSelect
        v-model="target"
        :label="t('masterdata.uom.target')"
        :search="findUnits"
        :resolve="units.get"
      />
      <div>
        <label for="uom-quantity">{{ t('masterdata.uom.quantity') }}</label>
        <EverHavenDecimalInput
          id="uom-quantity"
          v-model="quantity"
          required
          :allow-negative="false"
          :precision="12"
        />
      </div>
    </div>
    <div class="flex flex-wrap gap-2">
      <EverHavenButton
        variant="outline"
        :disabled="!source && !target"
        @click="[source, target] = [target, source]"
        >{{ t('masterdata.uom.swap') }}</EverHavenButton
      >
      <EverHavenButton
        variant="outline"
        :disabled="!source || !quantity"
        @click="calculate(false)"
        >{{ t('masterdata.uom.check_quantity') }}</EverHavenButton
      >
      <EverHavenButton type="submit" :disabled="!source || !target || !quantity">{{
        t('masterdata.uom.calculate')
      }}</EverHavenButton>
    </div>
    <p v-if="result" role="status">
      {{ t('masterdata.uom.result') }} <output>{{ result.targetQuantity }}</output> ({{
        result.ratioNum
      }}/{{ result.ratioDen }})
    </p>
    <p v-if="checkOk" role="status">{{ t('masterdata.uom.preview_ok') }}</p>
    <p v-if="problem" role="alert">{{ problem }}</p>
  </form>
  <EverHavenSuccessToast :message="notice" />
  <UnitEditor v-if="editor" v-bind="editor" @close="editor = undefined" @saved="saved" />
</template>
