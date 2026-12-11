<script setup lang="ts">
import { refreshLocaleResources } from '@/shared/i18n'
import { useForm } from '@tanstack/vue-form'
import { z } from '@/shared/lib/validation'
import { computed, ref } from 'vue'
import { useAuthSessionStore } from '@/shared/auth'
import { useLocale } from '@/shared/i18n'
import { ApiError, needsReload, requestFeedback } from '@/shared/api'
import { EverHavenButton, EverHavenFormField, EverHavenInput, submitWithFocus } from '@/shared/ui'
import { VxeColumn, VxeTable } from '@/shared/ui/data-table'
import { EverHavenModal } from '@/shared/ui/management'
import { localeApi, type LocaleRecord } from '../api/management'
import EverHavenDirectoryPanel from './EverHavenDirectoryPanel.vue'
import { useManagementList } from '../model/use-management-list'
import './system-i18n.css'

const { t } = useLocale()
const session = useAuthSessionStore()
const canWrite = computed(() => session.can('i18n:locale:write'))
const { visible, search, page, pages, loading, error, reload } = useManagementList(
  'locales',
  localeApi.page,
)
const action = ref<'create' | 'edit' | 'delete'>()
const target = ref<LocaleRecord>()
const opening = ref(false)
const modalTrigger = ref<HTMLElement>()
const saving = ref(false)
const blocked = ref(false)
const needsListRefresh = ref(false)
const feedback = ref('')
const notice = ref('')
const defaults = {
  localeCode: '',
  displayName: '',
  nativeName: '',
  enabled: true,
  defaultLocale: false,
  sortOrder: 0,
}
const textFields = ['localeCode', 'displayName', 'nativeName'] as const
const fieldErrors = ref<Record<string, string>>({})
const schema = z.object({
  localeCode: z.string().trim().min(1, 'common.required').max(35, 'common.invalidInput'),
  displayName: z.string().trim().min(1, 'common.required'),
  nativeName: z.string().trim().min(1, 'common.required'),
  sortOrder: z
    .string()
    .regex(/^-?\d+$/, 'common.invalidInput')
    .transform(Number)
    .pipe(
      z
        .number()
        .int()
        .min(-2147483648, 'common.invalidInput')
        .max(2147483647, 'common.invalidInput'),
    ),
  enabled: z.boolean(),
  defaultLocale: z.boolean(),
})
const form = useForm({
  defaultValues: { ...defaults, sortOrder: '0' },
  validators: { onSubmit: schema },
  onSubmit: async ({ value }) => submit(value),
})
const values = form.useStore((state) => state.values)

async function refresh() {
  if (await reload()) {
    needsListRefresh.value = false
  }
}

async function open(
  next: 'create' | 'edit' | 'delete',
  row: LocaleRecord | undefined,
  event: MouseEvent,
) {
  if (!canWrite.value || opening.value || needsListRefresh.value) return
  modalTrigger.value = event.currentTarget instanceof HTMLElement ? event.currentTarget : undefined
  opening.value = true
  feedback.value = notice.value = ''
  blocked.value = false
  try {
    target.value = row ? await localeApi.get(row.id) : undefined
    const snapshot = target.value ?? defaults
    const { localeCode, displayName, nativeName, enabled, defaultLocale, sortOrder } = snapshot
    form.reset({
      localeCode,
      displayName,
      nativeName,
      enabled,
      defaultLocale,
      sortOrder: String(sortOrder),
    })
    fieldErrors.value = {}
    action.value = next
  } catch (cause) {
    notice.value = requestFeedback(cause)
  } finally {
    opening.value = false
  }
}

function close() {
  if (!saving.value) action.value = undefined
}

async function submit(value: typeof values.value) {
  if (!canWrite.value || saving.value || blocked.value || !action.value) return
  saving.value = true
  feedback.value = ''
  const current = action.value
  fieldErrors.value = {}
  try {
    if (current === 'delete' && target.value) {
      await localeApi.delete(target.value.id, target.value.version)
    } else {
      const { localeCode, ...fields } = schema.parse(value)
      if (current === 'create') await localeApi.create({ ...fields, localeCode })
      else if (target.value) await localeApi.update(target.value.id, target.value.version, fields)
    }
    action.value = undefined
    notice.value = t(current === 'delete' ? 'common.deleted' : 'common.saved')
    void refreshLocaleResources()
    await refresh()
  } catch (cause) {
    blocked.value = needsReload(cause)
    needsListRefresh.value = blocked.value
    const violations = cause instanceof ApiError ? cause.violations : []
    for (const violation of violations) fieldErrors.value[violation.field] = violation.message
    if (
      !violations.length ||
      violations.some(({ field }) => ![...textFields, 'sortOrder'].some((name) => name === field))
    ) {
      feedback.value = requestFeedback(cause, true)
    }
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <EverHavenDirectoryPanel
    v-model:search="search"
    v-model:page="page"
    :title="t('navigation.languages')"
    :loading="loading"
    :error="error"
    :empty="!visible.length"
    :can-create="canWrite"
    :pages="pages"
    :busy="opening || saving || needsListRefresh"
    @refresh="refresh"
    @create="open('create', undefined, $event)"
  >
    <VxeTable
      class="everhaven-data-table"
      :data="visible"
      :row-config="{ keyField: 'id', useKey: true, isHover: true }"
      show-overflow="title"
    >
      <VxeColumn field="localeCode" :title="t('system.locales.code')" min-width="120">
        <template #default="{ row }">{{ row.localeCode }}</template>
      </VxeColumn>
      <VxeColumn field="displayName" :title="t('system.locales.name')" min-width="120">
        <template #default="{ row }">{{ row.displayName }}</template>
      </VxeColumn>
      <VxeColumn field="nativeName" :title="t('system.locales.nativeName')" min-width="120">
        <template #default="{ row }">{{ row.nativeName }}</template>
      </VxeColumn>
      <VxeColumn field="enabled" :title="t('common.enabled')" min-width="120">
        <template #default="{ row }">{{
          t(row.enabled ? 'common.enabled' : 'common.disabled')
        }}</template>
      </VxeColumn>
      <VxeColumn field="defaultLocale" :title="t('system.locales.default')" min-width="120">
        <template #default="{ row }">{{
          row.defaultLocale ? t('system.locales.default') : '—'
        }}</template>
      </VxeColumn>
      <VxeColumn field="sortOrder" :title="t('system.locales.order')" min-width="120">
        <template #default="{ row }">{{ row.sortOrder }}</template>
      </VxeColumn>
      <VxeColumn v-if="canWrite" :title="t('common.actions')" width="205">
        <template #default="{ row }">
          <div class="directory-row-actions">
            <div class="flex gap-2">
              <EverHavenButton
                variant="outline"
                :disabled="opening || needsListRefresh"
                @click="open('edit', row, $event)"
                >{{ t('common.edit') }}</EverHavenButton
              >
              <EverHavenButton
                variant="ghost"
                :disabled="row.defaultLocale || opening || needsListRefresh"
                @click="open('delete', row, $event)"
                >{{ t('common.delete') }}</EverHavenButton
              >
            </div>
          </div>
        </template>
      </VxeColumn>
    </VxeTable>
  </EverHavenDirectoryPanel>
  <div class="mt-3 flex items-center gap-3">
    <p v-if="notice" role="status">{{ notice }}</p>
    <EverHavenButton
      v-if="needsListRefresh"
      variant="outline"
      :disabled="loading"
      @click="refresh"
      >{{ t('common.reload') }}</EverHavenButton
    >
  </div>

  <EverHavenModal
    :open="!!action && canWrite"
    :title="action ? t('system.locales.' + action) : ''"
    :description="
      action === 'delete'
        ? t('system.locales.deleteConfirm', [target?.localeCode ?? ''])
        : t('system.locales.defaultHint')
    "
    :close-label="t('common.close')"
    :trigger="modalTrigger"
    :busy="saving"
    :busy-text="t('common.saving')"
    @close="close"
  >
    <form
      id="locale-editor-form"
      class="system-fields"
      novalidate
      @submit.prevent="
        !saving &&
        !blocked &&
        submitWithFocus($event, () => (action === 'delete' ? submit(values) : form.handleSubmit()))
      "
    >
      <fieldset v-if="action !== 'delete'" class="system-fields" :disabled="saving">
        <form.Field
          v-for="name in [...textFields, 'sortOrder' as const]"
          :key="name"
          :name="name"
          v-slot="{ field }"
        >
          <EverHavenFormField
            :id="'locale-' + name"
            :label="
              t(
                {
                  localeCode: 'system.locales.code',
                  displayName: 'system.locales.name',
                  nativeName: 'system.locales.nativeName',
                  sortOrder: 'system.locales.order',
                }[name],
              )
            "
            :error="
              fieldErrors[name] ||
              (field.state.meta.errors[0] ? t(field.state.meta.errors[0].message) : undefined)
            "
            v-slot="{ id, invalid, describedBy }"
          >
            <EverHavenInput
              :id="id"
              :model-value="field.state.value"
              :readonly="name === 'localeCode' && action === 'edit'"
              :inputmode="name === 'sortOrder' ? 'numeric' : undefined"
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
        <div class="system-flags">
          <label
            ><input
              type="checkbox"
              :checked="values.enabled"
              :disabled="values.defaultLocale"
              @change="form.setFieldValue('enabled', ($event.target as HTMLInputElement).checked)"
            />{{ t('common.enabled') }}</label
          >
          <label
            ><input
              type="checkbox"
              :checked="values.defaultLocale"
              :disabled="target?.defaultLocale || !values.enabled"
              @change="
                form.setFieldValue('defaultLocale', ($event.target as HTMLInputElement).checked)
              "
            />{{ t('system.locales.default') }}</label
          >
        </div>
      </fieldset>
      <p v-if="feedback" role="alert" class="text-destructive">{{ feedback }}</p>
    </form>
    <template #footer>
      <EverHavenButton variant="outline" :disabled="saving" @click="close">{{
        t('common.close')
      }}</EverHavenButton>
      <EverHavenButton
        type="submit"
        form="locale-editor-form"
        :loading="saving"
        :disabled="blocked"
        :variant="action === 'delete' ? 'destructive' : 'default'"
      >
        {{ t(action === 'delete' ? 'common.delete' : 'common.save') }}
      </EverHavenButton>
    </template>
  </EverHavenModal>
</template>
