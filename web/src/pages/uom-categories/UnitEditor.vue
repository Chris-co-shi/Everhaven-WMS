<script setup lang="ts">
import { onScopeDispose, ref } from 'vue'
import { useForm } from '@tanstack/vue-form'
import { ApiError, formFeedback, requestFeedback } from '@/shared/api'
import { useAuthSessionStore } from '@/shared/auth'
import { useLocale } from '@/shared/i18n'
import {
  EverHavenButton,
  EverHavenFormField,
  EverHavenInput,
  EverHavenReferenceSelect,
  submitWithFocus,
} from '@/shared/ui'
import { EverHavenModal } from '@/shared/ui/management'
import { catalogOperations, categories, units, type Unit } from './api'

const props = defineProps<{ unit?: Unit }>()
const emit = defineEmits<{ close: []; saved: [code: string] }>()
const { t } = useLocale()
const session = useAuthSessionStore()
const fields = ['code', 'name', 'symbol', 'defaultScale', 'refNum', 'refDen'] as const
const fieldLabels = {
  code: 'masterdata.uom.unit_code',
  name: 'masterdata.uom.unit_name',
  symbol: 'masterdata.uom.symbol',
  defaultScale: 'masterdata.uom.default_scale',
  refNum: 'masterdata.uom.ref_num',
  refDen: 'masterdata.uom.ref_den',
} as const
const fieldErrors = ref<Partial<Record<(typeof fields)[number], string>>>({})
const problem = ref('')
const revision = ref(props.unit?.revision)
const current = ref<Unit>()
const stale = ref(false)
const uncertain = ref<string>()
const checkingReceipt = ref(false)
const scope = new AbortController()
onScopeDispose(() => scope.abort())
const canChooseCategory = () => session.can('masterdata:uom-categories:read')

const form = useForm({
  defaultValues: {
    code: props.unit?.code ?? '',
    name: props.unit?.name ?? '',
    symbol: props.unit?.symbol ?? '',
    defaultScale: String(props.unit?.defaultScale ?? 0),
    categoryId: props.unit?.categoryId ?? '',
    referenceUnit: props.unit?.referenceUnit ?? false,
    refNum: props.unit?.refNum ?? '',
    refDen: props.unit?.refDen ?? '',
  },
  onSubmit: async ({ value }) => {
    if (stale.value || uncertain.value) return
    fieldErrors.value = {}
    problem.value = ''
    const requestId = crypto.randomUUID()
    try {
      await units.save(
        {
          id: props.unit?.id,
          revision: revision.value,
          categoryId: value.categoryId,
          code: value.code,
          name: value.name,
          symbol: value.symbol || null,
          defaultScale: Number(value.defaultScale),
          referenceUnit: value.referenceUnit,
          refNum: value.referenceUnit ? '1' : value.refNum || null,
          refDen: value.referenceUnit ? '1' : value.refDen || null,
        },
        requestId,
      )
      if (!scope.signal.aborted) emit('saved', value.code)
    } catch (error) {
      if (scope.signal.aborted) return
      if (error instanceof ApiError && error.writeOutcomeUnknown) uncertain.value = requestId
      stale.value =
        error instanceof ApiError && ['MD_UNIT_STALE', 'DATA_VERSION_CONFLICT'].includes(error.code)
      const feedback = formFeedback(error, fields)
      fieldErrors.value = feedback.fieldErrors
      problem.value = feedback.message
    }
  },
})
const busy = form.useStore((state) => state.isSubmitting)
const isReference = form.useStore((state) => state.values.referenceUnit)
const findCategory = (keyword: string, pageNo: number, signal: AbortSignal) =>
  categories.page({ pageNo, pageSize: 30, params: { keyword, status: 'ENABLED' } }, signal)

async function recover() {
  const key = uncertain.value
  if (!key || checkingReceipt.value) return
  checkingReceipt.value = true
  try {
    await catalogOperations.receipt('unit', key, 'save', scope.signal)
    if (!scope.signal.aborted) emit('saved', form.state.values.code)
  } catch (error) {
    if (!scope.signal.aborted) problem.value = requestFeedback(error)
  } finally {
    checkingReceipt.value = false
  }
}

async function reload() {
  if (!props.unit) return
  try {
    current.value = await units.get(props.unit.id, scope.signal)
  } catch (error) {
    if (!scope.signal.aborted) problem.value = requestFeedback(error)
  }
}

function confirmLatest() {
  if (!current.value) return
  revision.value = current.value.revision
  problem.value = ''
  stale.value = false
  current.value = undefined
}
</script>

<template>
  <EverHavenModal
    open
    :title="t(unit ? 'masterdata.uom.edit_unit' : 'masterdata.uom.create_unit')"
    :description="t('masterdata.uom.ratio')"
    :close-label="t('common.close')"
    :busy="busy"
    :busy-text="t('common.saving')"
    :width="520"
    @close="emit('close')"
  >
    <form
      id="unit-editor"
      class="everhaven-form-section"
      @submit.prevent="(event) => submitWithFocus(event, form.handleSubmit)"
    >
      <form.Field name="categoryId" v-slot="{ field }">
        <EverHavenReferenceSelect
          v-if="canChooseCategory()"
          :model-value="field.state.value"
          :label="t('masterdata.uom.category')"
          :search="findCategory"
          :resolve="categories.get"
          @update:model-value="field.handleChange"
        />
        <p v-else>{{ unit?.categoryName }}</p>
      </form.Field>
      <form.Field v-for="name in fields" :key="name" :name="name" v-slot="{ field }">
        <EverHavenFormField
          v-if="!isReference || (name !== 'refNum' && name !== 'refDen')"
          :id="'unit-' + name"
          :label="t(fieldLabels[name])"
          :error="fieldErrors[name]"
          :required="name === 'code' || name === 'name' || name === 'defaultScale'"
          v-slot="{ id, describedBy, invalid }"
        >
          <EverHavenInput
            :id="id"
            :model-value="field.state.value"
            :type="name === 'defaultScale' ? 'number' : 'text'"
            :min="name === 'defaultScale' ? 0 : undefined"
            :max="name === 'defaultScale' ? 12 : undefined"
            :required="name === 'code' || name === 'name' || name === 'defaultScale'"
            :aria-invalid="invalid"
            :aria-describedby="describedBy"
            @update:model-value="field.handleChange"
          />
        </EverHavenFormField>
      </form.Field>
      <form.Field name="referenceUnit" v-slot="{ field }">
        <label class="flex items-center gap-2">
          <input
            type="checkbox"
            :checked="field.state.value"
            @change="field.handleChange(!field.state.value)"
          />
          {{ t('masterdata.uom.reference_unit') }} (1/1)
        </label>
      </form.Field>
      <p v-if="problem" role="alert">{{ problem }}</p>
      <EverHavenButton
        v-if="uncertain"
        variant="outline"
        :disabled="checkingReceipt"
        @click="recover"
      >
        {{ t('masterdata.uom.check_receipt') }}
      </EverHavenButton>
      <template v-if="stale">
        <EverHavenButton variant="outline" @click="reload">{{
          t('common.refresh')
        }}</EverHavenButton>
        <div v-if="current" class="grid gap-2">
          <p>
            {{ current.code }} · {{ current.name }} · {{ current.categoryName }} ·
            {{ current.symbol }} · {{ current.defaultScale }} · {{ current.refNum ?? '—' }}/{{
              current.refDen ?? '—'
            }}
          </p>
          <EverHavenButton variant="outline" @click="confirmLatest">{{
            t('ux.write.confirmLatest')
          }}</EverHavenButton>
        </div>
      </template>
    </form>
    <template #footer>
      <EverHavenButton variant="outline" @click="emit('close')">{{
        t('common.cancel')
      }}</EverHavenButton>
      <EverHavenButton type="submit" form="unit-editor" :disabled="busy || stale || !!uncertain">{{
        t('common.save')
      }}</EverHavenButton>
    </template>
  </EverHavenModal>
</template>
