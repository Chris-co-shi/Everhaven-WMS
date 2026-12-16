<script setup lang="ts">
import { onScopeDispose, ref, shallowRef } from 'vue'
import { useForm } from '@tanstack/vue-form'
import { useMutation } from '@tanstack/vue-query'
import { z } from '@/shared/lib/validation'
import { ApiError, formFeedback, needsReload, requestFeedback } from '@/shared/api'
import { useLocale } from '@/shared/i18n'
import { EverHavenButton, EverHavenFormField, EverHavenInput, submitWithFocus } from '@/shared/ui'
import { EverHavenModal } from '@/shared/ui/management'
import { catalogOperations, categories, type Category, type CategoryInput } from './api'

const props = defineProps<{ record?: Category; trigger?: HTMLElement }>()
const emit = defineEmits<{ close: [refresh: boolean]; saved: [code: string] }>()
const { t } = useLocale()
const text = z
  .string()
  .refine((value) => !!value.trim(), 'common.required')
  .refine((value) => Array.from(value).length <= 255, 'common.maxLength255')
const schema = z.object({ code: text, name: text })
const names = ['code', 'name'] as const
type Name = (typeof names)[number]
const fieldErrors = ref<Partial<Record<Name, string>>>({})
const globalError = ref('')
const blocked = ref(false)
const uncertain = ref<string>()
const checkingReceipt = ref(false)
const stale = ref(false)
const current = shallowRef(props.record)
const latest = shallowRef<Category>()
const readError = ref('')
const reloading = ref(false)
const scope = new AbortController()
onScopeDispose(() => scope.abort())

async function reload() {
  if (!current.value || reloading.value) return
  reloading.value = true
  latest.value = undefined
  readError.value = ''
  try {
    latest.value = await categories.get(current.value.id, scope.signal)
  } catch (error) {
    if (!scope.signal.aborted) readError.value = requestFeedback(error)
  } finally {
    reloading.value = false
  }
}

function confirmLatest() {
  if (!stale.value || !latest.value) return
  current.value = latest.value
  latest.value = undefined
  blocked.value = stale.value = false
  globalError.value = ''
}

const mutation = useMutation({
  mutationFn: async ({ data, requestId }: { data: CategoryInput; requestId: string }) => {
    await categories.save(data, requestId)
  },
})

const form = useForm({
  defaultValues: { code: props.record?.code ?? '', name: props.record?.name ?? '' },
  validators: { onSubmit: schema },
  onSubmit: async ({ value }) => {
    if (blocked.value) return
    fieldErrors.value = {}
    globalError.value = ''
    const requestId = crypto.randomUUID()
    try {
      const fields = schema.parse(value)
      await mutation.mutateAsync({
        data: { ...fields, id: current.value?.id, revision: current.value?.revision },
        requestId,
      })
      emit('saved', fields.code)
    } catch (error) {
      blocked.value = needsReload(error)
      if (error instanceof ApiError && error.writeOutcomeUnknown) uncertain.value = requestId
      stale.value =
        error instanceof ApiError &&
        ['UOM_CATEGORY_STALE', 'DATA_VERSION_CONFLICT'].includes(error.code)
      const feedback = formFeedback(error, names)
      fieldErrors.value = feedback.fieldErrors
      globalError.value = feedback.message
    }
  },
})
const busy = form.useStore((state) => state.isSubmitting)

async function recover() {
  const key = uncertain.value
  if (!key || checkingReceipt.value) return
  checkingReceipt.value = true
  try {
    await catalogOperations.receipt('category', key, 'save', scope.signal)
    if (!scope.signal.aborted) emit('saved', form.state.values.code)
  } catch (error) {
    if (!scope.signal.aborted) globalError.value = requestFeedback(error)
  } finally {
    checkingReceipt.value = false
  }
}

function close() {
  if (!busy.value)
    emit('close', blocked.value || current.value?.revision !== props.record?.revision)
}

function submit(event: Event) {
  if (!busy.value && !blocked.value && !reloading.value)
    void submitWithFocus(event, form.handleSubmit)
}
</script>

<template>
  <EverHavenModal
    open
    :title="t(record ? 'uom.category.edit' : 'uom.category.create')"
    :description="t('uom.category.editDescription')"
    :trigger="trigger"
    :close-label="t('common.close')"
    :busy="busy"
    :busy-text="t('common.saving')"
    :width="480"
    @close="close"
  >
    <form id="category-editor" class="everhaven-form-section" novalidate @submit.prevent="submit">
      <form.Field v-for="name in names" :key="name" v-slot="{ field }" :name="name">
        <EverHavenFormField
          :id="'category-' + name"
          :label="t('uom.category.' + name)"
          required
          :error="
            fieldErrors[name] ||
            (field.state.meta.errors[0] ? t(field.state.meta.errors[0].message) : undefined)
          "
          v-slot="{ id, invalid, describedBy }"
        >
          <EverHavenInput
            :id="id"
            required
            :model-value="field.state.value"
            :aria-invalid="invalid"
            :aria-describedby="describedBy"
            @blur="field.handleBlur"
            @update:model-value="
              (value) => {
                delete fieldErrors[name]
                field.handleChange(value)
              }
            "
          />
        </EverHavenFormField>
      </form.Field>
      <p v-if="globalError" class="text-destructive" role="alert" tabindex="-1">
        {{ globalError }}
      </p>
      <template v-if="blocked && current">
        <EverHavenButton variant="outline" :disabled="reloading" @click="reload">
          {{ t('ux.write.readLatest') }}
        </EverHavenButton>
        <p v-if="readError" role="alert" class="text-destructive">{{ readError }}</p>
        <dl v-if="latest" class="grid gap-1 break-all">
          <dt>{{ t('ux.write.latestFields') }}</dt>
          <dd>{{ t('uom.category.code') }} · {{ latest.code }}</dd>
          <dd>{{ t('uom.category.name') }} · {{ latest.name }}</dd>
        </dl>
        <EverHavenButton v-if="latest && stale" variant="outline" @click="confirmLatest">
          {{ t('ux.write.confirmLatest') }}
        </EverHavenButton>
      </template>
      <p v-if="blocked && !stale">{{ t('ux.write.checkResult') }}</p>
      <EverHavenButton
        v-if="uncertain"
        variant="outline"
        :disabled="checkingReceipt"
        @click="recover"
      >
        {{ t('masterdata.uom.check_receipt') }}
      </EverHavenButton>
    </form>
    <template #footer>
      <div class="everhaven-form-actions">
        <EverHavenButton variant="outline" :disabled="busy" @click="close">{{
          t('common.cancel')
        }}</EverHavenButton>
        <EverHavenButton type="submit" form="category-editor" :disabled="busy || blocked">{{
          t('common.save')
        }}</EverHavenButton>
      </div>
    </template>
  </EverHavenModal>
</template>
