<script setup lang="ts">
import { onScopeDispose, ref, shallowRef } from 'vue'
import { useForm } from '@tanstack/vue-form'
import { useMutation } from '@tanstack/vue-query'
import { z } from '@/shared/lib/validation'
import { ApiError, needsReload, requestFeedback } from '@/shared/api'
import { useLocale } from '@/shared/i18n'
import { EverHavenButton, EverHavenFormField, EverHavenInput, submitWithFocus } from '@/shared/ui'
import { EverHavenModal } from '@/shared/ui/management'
import { categories, type Category, type CategoryInput } from './api'

const props = defineProps<{ record?: Category; deleting: boolean; trigger?: HTMLElement }>()
const emit = defineEmits<{ close: [refresh: boolean]; saved: [deleted: boolean, code: string] }>()
const { t } = useLocale()
const text = z
  .string()
  .trim()
  .min(1, 'common.required')
  .refine((value) => Array.from(value).length <= 255, 'common.maxLength255')
const schema = z.object({ code: text, name: text })
const names = ['code', 'name'] as const
type Name = (typeof names)[number]
const fieldErrors = ref<Partial<Record<Name, string>>>({})
const globalError = ref('')
const blocked = ref(false)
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
  mutationFn: async (data: CategoryInput) => {
    if (props.deleting && current.value) await categories.delete(current.value)
    else await categories.save(data)
  },
})

const form = useForm({
  defaultValues: { code: props.record?.code ?? '', name: props.record?.name ?? '' },
  validators: { onSubmit: schema },
  onSubmit: async ({ value }) => {
    if (blocked.value) return
    fieldErrors.value = {}
    globalError.value = ''
    try {
      const fields = props.deleting ? value : schema.parse(value)
      await mutation.mutateAsync({
        ...fields,
        id: current.value?.id,
        revision: current.value?.revision,
      })
      emit('saved', props.deleting, fields.code)
    } catch (error) {
      blocked.value = needsReload(error)
      stale.value =
        error instanceof ApiError &&
        ['UOM_CATEGORY_STALE', 'DATA_VERSION_CONFLICT'].includes(error.code)
      const violations = error instanceof ApiError ? error.violations : []
      for (const violation of violations) {
        const name = names.find((field) => field === violation.field)
        if (name && !props.deleting) fieldErrors.value[name] = violation.message
      }
      if (
        blocked.value ||
        !violations.length ||
        violations.some((entry) => !names.some((name) => name === entry.field))
      )
        globalError.value = requestFeedback(error, true)
    }
  },
})
const busy = form.useStore((state) => state.isSubmitting)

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
    :title="t(deleting ? 'common.delete' : record ? 'uom.category.edit' : 'uom.category.create')"
    :description="
      deleting ? t('uom.category.delete', [record?.code ?? '']) : t('uom.category.editDescription')
    "
    :trigger="trigger"
    :close-label="t('common.close')"
    :busy="busy"
    :busy-text="t('common.saving')"
    :width="480"
    @close="close"
  >
    <form id="category-editor" class="everhaven-form-section" novalidate @submit.prevent="submit">
      <template v-if="!deleting">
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
      </template>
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
    </form>
    <template #footer>
      <div class="everhaven-form-actions">
        <EverHavenButton variant="outline" :disabled="busy" @click="close">{{
          t('common.cancel')
        }}</EverHavenButton>
        <EverHavenButton
          type="submit"
          form="category-editor"
          :variant="deleting ? 'destructive' : 'default'"
          :disabled="busy || blocked"
          >{{ t(deleting ? 'common.delete' : 'common.save') }}</EverHavenButton
        >
      </div>
    </template>
  </EverHavenModal>
</template>
