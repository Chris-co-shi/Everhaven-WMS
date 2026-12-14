<script setup lang="ts">
import { EverHavenSuccessToast } from '@/shared/ui/management'
import { refreshLocaleResources } from '@/shared/i18n'
import { useForm } from '@tanstack/vue-form'
import { z } from '@/shared/lib/validation'
import { useWindowSize } from '@vueuse/core'
import { computed, ref } from 'vue'
import { useAuthSessionStore } from '@/shared/auth'
import { useLocale } from '@/shared/i18n'
import { formatDecimal } from '@/shared/preferences'
import { ApiError, needsReload, requestFeedback } from '@/shared/api'
import { EverHavenButton, EverHavenFormField, EverHavenInput, submitWithFocus } from '@/shared/ui'
import { VxeColumn, VxeTable } from '@/shared/ui/data-table'
import { EverHavenModal } from '@/shared/ui/management'
import { localeApi, type LocaleRecord } from '../api/management'
import EverHavenDirectoryPanel from './EverHavenDirectoryPanel.vue'
import { useDirectoryWriteReview } from '../model/use-directory-write-review'
import { useManagementList } from '../model/use-management-list'
import './system-i18n.css'

const { t } = useLocale()
const session = useAuthSessionStore()
const canWrite = computed(() => session.can('i18n:locale:write'))
const canSetDefault = computed(() => session.can('system:preferences:manage'))
const { height } = useWindowSize()
const tableHeight = computed(() => Math.max(200, height.value - 280))
const { visible, total, search, keyword, page, pages, loading, error, reload } = useManagementList(
  'locales',
  localeApi.page,
)
const action = ref<'create' | 'edit' | 'delete'>()
const target = ref<LocaleRecord>()
const opening = ref(false)
const modalTrigger = ref<HTMLElement>()
const saving = ref(false)
const blocked = ref(false)
const review = useDirectoryWriteReview<LocaleRecord>()
const { latest, stale, checking, readError } = review
const needsListRefresh = ref(false)
const feedback = ref('')
const notice = ref('')
const success = ref('')
const defaults = {
  localeCode: '',
  displayName: '',
  nativeName: '',
  enabled: false,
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
  success.value = ''
  feedback.value = notice.value = ''
  blocked.value = false
  review.reset()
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
  if (saving.value || checking.value) return
  action.value = undefined
  if (needsListRefresh.value) void refresh()
}

function readLatest() {
  const record = target.value
  if (record) void review.read(() => localeApi.get(record.id))
}

function confirmLatest() {
  if (!stale.value || !latest.value) return
  target.value = latest.value
  blocked.value = false
  feedback.value = ''
  review.reset()
}

async function submit(value: typeof values.value) {
  if (!canWrite.value || saving.value || blocked.value || !action.value) return
  saving.value = true
  success.value = ''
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
    success.value = t(current === 'delete' ? 'ux.write.deletedObject' : 'ux.write.savedObject', [
      value.localeCode,
    ])
    void refreshLocaleResources()
    await refresh()
  } catch (cause) {
    blocked.value = needsReload(cause)
    review.reject(cause)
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
    :search-label="t('system.locales.searchname')"
    :loading="loading"
    :error="error"
    :empty="!visible.length"
    :filtered="!!keyword"
    :can-create="canWrite"
    :pages="pages"
    :total="total"
    :busy="opening || saving || needsListRefresh"
    @refresh="refresh"
    @create="open('create', undefined, $event)"
  >
    <VxeTable
      class="everhaven-data-table"
      :data="visible"
      :row-config="{ keyField: 'id', useKey: true, isHover: true }"
      show-overflow="title"
      :max-height="tableHeight"
    >
      <VxeColumn field="localeCode" :title="t('system.locales.code')" min-width="120">
        <template #default="{ row }"
          ><span class="everhaven-table-text" tabindex="0">{{ row.localeCode }}</span></template
        >
      </VxeColumn>
      <VxeColumn field="displayName" :title="t('system.locales.name')" min-width="120">
        <template #default="{ row }"
          ><span class="everhaven-table-text" tabindex="0">{{ row.displayName }}</span></template
        >
      </VxeColumn>
      <VxeColumn field="nativeName" :title="t('system.locales.nativeName')" min-width="120">
        <template #default="{ row }"
          ><span class="everhaven-table-text" tabindex="0">{{ row.nativeName }}</span></template
        >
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
      <VxeColumn field="sortOrder" :title="t('system.locales.order')" min-width="120" align="right">
        <template #default="{ row }"
          ><span class="tabular-nums">{{ formatDecimal(String(row.sortOrder)) }}</span></template
        >
      </VxeColumn>
      <VxeColumn v-if="canWrite" :title="t('common.actions')" width="205">
        <template #default="{ row }">
          <div class="directory-row-actions">
            <div class="flex gap-2">
              <EverHavenButton
                variant="ghost"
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
    <p v-if="notice" role="alert">{{ notice }}</p>
    <EverHavenSuccessToast :message="success" />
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
    :busy="saving || checking"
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
            :required="name !== 'localeCode' || action === 'create'"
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
              :disabled="values.defaultLocale || action === 'create'"
              @change="form.setFieldValue('enabled', ($event.target as HTMLInputElement).checked)"
            />{{ t('common.enabled') }}</label
          >
          <label
            ><input
              type="checkbox"
              :checked="values.defaultLocale"
              :disabled="!canSetDefault || target?.defaultLocale || !values.enabled"
              @change="
                form.setFieldValue('defaultLocale', ($event.target as HTMLInputElement).checked)
              "
            />{{ t('system.locales.default') }}</label
          >
        </div>
      </fieldset>
      <p v-if="feedback" role="alert" class="text-destructive">{{ feedback }}</p>
    </form>

    <div v-if="blocked" class="system-fields">
      <EverHavenButton v-if="target" variant="outline" :disabled="checking" @click="readLatest">
        {{ t('ux.write.readLatest') }}
      </EverHavenButton>
      <p v-if="readError" role="alert" class="text-destructive">{{ readError }}</p>
      <dl v-if="latest" class="grid gap-1 break-all">
        <dt>{{ t('ux.write.latestFields') }}</dt>
        <dd>{{ t('system.locales.code') }} · {{ latest.localeCode ?? '—' }}</dd>
        <dd>{{ t('system.locales.name') }} · {{ latest.displayName ?? '—' }}</dd>
        <dd>{{ t('system.locales.nativeName') }} · {{ latest.nativeName ?? '—' }}</dd>
        <dd>{{ t('system.locales.order') }} · {{ latest.sortOrder ?? '—' }}</dd>
        <dd>{{ t(latest.enabled ? 'common.enabled' : 'common.disabled') }}</dd>
        <dd v-if="latest.defaultLocale">{{ t('system.locales.default') }}</dd>
      </dl>
      <EverHavenButton v-if="latest && stale" variant="outline" @click="confirmLatest">
        {{ t('ux.write.confirmLatest') }}
      </EverHavenButton>
      <p v-if="!stale">{{ t('ux.write.checkResult') }}</p>
    </div>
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
