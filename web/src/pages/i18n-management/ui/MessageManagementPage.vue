<script setup lang="ts">
import { EverHavenSuccessToast } from '@/shared/ui/management'
import { refreshLocaleResources } from '@/shared/i18n'
import { useForm } from '@tanstack/vue-form'
import { z } from '@/shared/lib/validation'
import { useWindowSize } from '@vueuse/core'
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useAuthSessionStore } from '@/shared/auth'
import { useLocale } from '@/shared/i18n'
import { ApiError, formFeedback, needsReload, requestFeedback } from '@/shared/api'
import {
  EverHavenButton,
  EverHavenFormField,
  EverHavenInput,
  EverHavenSelect,
  EverHavenTextarea,
  submitWithFocus,
} from '@/shared/ui'
import { VxeColumn, VxeTable } from '@/shared/ui/data-table'
import { EverHavenModal } from '@/shared/ui/management'
import { messageApi, type MessageDetail, type MessageSummary } from '../api/management'
import EverHavenDirectoryPanel from './EverHavenDirectoryPanel.vue'
import { useDirectoryWriteReview } from '../model/use-directory-write-review'
import { useManagementList } from '../model/use-management-list'
import { useLocaleOptions } from '../model/use-locale-options'
import './system-i18n.css'

const { t } = useLocale()
const session = useAuthSessionStore()
const canManageCatalog = computed(() => session.can('i18n:message:write'))
const canWrite = computed(() => canManageCatalog.value || session.can('i18n:translation:write'))
const confirmingRestore = ref(false)
const { height } = useWindowSize()
const tableHeight = computed(() => Math.max(200, height.value - 280))
const { locales, localeError, loadLocales } = useLocaleOptions()
const translationLocales = computed(() =>
  [...locales.value].sort((a, b) => a.sortOrder - b.sortOrder),
)
const sourceLocale = computed(() => translationLocales.value.find((item) => item.defaultLocale))
const route = useRoute()
const targetSelection = computed(() =>
  typeof route.query.target === 'string' ? route.query.target : '',
)
const defaultTarget = computed(
  () =>
    translationLocales.value.find((item) => !item.defaultLocale && item.enabled) ??
    sourceLocale.value ??
    translationLocales.value[0],
)
const targetLocale = computed(
  () =>
    translationLocales.value.find((item) => item.localeCode === targetSelection.value) ??
    defaultTarget.value,
)
const advanced = computed(() => route.query.key === '1')
const filter = computed(() => ({
  targetLocale: targetLocale.value?.localeCode,
  messageKeySearch: advanced.value,
}))
const { visible, total, search, keyword, page, pages, loading, error, reload, apply, reset } =
  useManagementList('messages', messageApi.page, filter)
function localeLabel(nativeName: string, code: string) {
  return `${nativeName} (${code})`
}
const languageOptions = computed(() =>
  translationLocales.value.map((item) => ({
    value: item.localeCode,
    label: localeLabel(item.nativeName, item.localeCode),
  })),
)
const action = ref<'create' | 'edit'>()
const detail = ref<MessageDetail>()
const opening = ref(false)
const modalTrigger = ref<HTMLElement>()
const saving = ref(false)
const blocked = ref(false)
const review = useDirectoryWriteReview<MessageDetail>()
const { latest, stale, checking, readError } = review
const needsListRefresh = ref(false)
const feedback = ref('')
const notice = ref('')
const success = ref('')
const definitionSchema = z.object({
  messageKey: z
    .string()
    .max(160, 'common.invalidInput')
    .regex(/^[A-Za-z][A-Za-z0-9]*(?:[._-][A-Za-z0-9]+)*$/, 'common.invalidInput'),
  context: z.string().max(1000, 'common.invalidInput'),
  enabled: z.boolean(),
})
const translationSchema = z.object({
  localeCode: z.string().min(1, 'common.required'),
  messageText: z
    .string()
    .max(4096, 'common.invalidInput')
    .refine((text) => {
      return (
        !!text.trim() &&
        [...text].every((character) => {
          const code = character.charCodeAt(0)
          return code >= 32 && (code < 127 || code > 159)
        })
      )
    }, 'common.invalidInput'),
})
const definitionForm = useForm({
  defaultValues: { messageKey: '', context: '', enabled: true },
  validators: { onSubmit: definitionSchema },
  onSubmit: async ({ value }) => saveDefinition(value),
})
const translationForm = useForm({
  defaultValues: { localeCode: '', messageText: '' },
  validators: { onSubmit: translationSchema },
  onSubmit: async ({ value }) => saveTranslation(value),
})
const translation = translationForm.useStore((state) => state.values)
const definitionErrors = ref<Record<string, string>>({})
const translationErrors = ref<Record<string, string>>({})
const duplicates = ref<string[]>([])

watch(
  () => translation.value.messageText,
  () => {
    duplicates.value = []
  },
)

function selectTranslation(code: string) {
  translationErrors.value = {}
  duplicates.value = []
  confirmingRestore.value = false
  translationForm.reset({
    localeCode: code,
    messageText:
      detail.value?.translations.find((item) => item.localeCode === code)?.messageText ?? '',
  })
}

watch(targetLocale, (item) => {
  if (action.value && !translation.value.localeCode && item) selectTranslation(item.localeCode)
})

async function refresh() {
  const [messagesLoaded] = await Promise.all([reload(), loadLocales()])
  if (messagesLoaded) needsListRefresh.value = false
}

onMounted(loadLocales)

async function open(next: 'create' | 'edit', row: MessageSummary | undefined, event: MouseEvent) {
  if (
    !canWrite.value ||
    (next === 'create' && !canManageCatalog.value) ||
    opening.value ||
    needsListRefresh.value
  )
    return
  modalTrigger.value = event.currentTarget instanceof HTMLElement ? event.currentTarget : undefined
  opening.value = true
  success.value = ''
  feedback.value = notice.value = ''
  blocked.value = false
  review.reset()
  duplicates.value = []
  try {
    detail.value = row ? await messageApi.get(row.messageKey) : undefined
    const snapshot = detail.value
    definitionForm.reset({
      messageKey: snapshot?.messageKey ?? '',
      context: snapshot?.context ?? '',
      enabled: snapshot?.enabled ?? true,
    })
    definitionErrors.value = {}
    selectTranslation(targetLocale.value?.localeCode ?? '')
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
  const record = detail.value
  if (record) void review.read(() => messageApi.get(record.messageKey))
}

function confirmLatest() {
  if (!stale.value || !latest.value) return
  detail.value = latest.value
  blocked.value = false
  feedback.value = ''
  review.reset()
}

function handleWriteError(
  cause: unknown,
  errors: Record<string, string>,
  fields: string[],
  fallbackField?: string,
) {
  blocked.value = needsReload(cause)
  review.reject(cause)
  needsListRefresh.value = blocked.value
  const result = formFeedback(cause, fields, fallbackField)
  Object.assign(errors, result.fieldErrors)
  feedback.value = result.message
}

async function saveDefinition(value: z.infer<typeof definitionSchema>) {
  if (!canManageCatalog.value || saving.value || blocked.value || !action.value) return
  saving.value = true
  success.value = ''
  feedback.value = ''
  definitionErrors.value = {}
  try {
    const fields = { context: value.context || null, enabled: value.enabled }
    if (action.value === 'create') {
      // 按 Framework 规则只做小写化，空白或非法字符由输入约束及服务端拒绝。
      detail.value = await messageApi.create({
        ...fields,
        messageKey: value.messageKey.toLowerCase(),
      })
      definitionForm.reset({ ...value, messageKey: detail.value.messageKey })
      action.value = 'edit'
    } else if (detail.value) {
      detail.value = await messageApi.update(detail.value.messageKey, detail.value.version, fields)
    }
    success.value = t('ux.write.savedObject', [detail.value?.messageKey ?? value.messageKey])
    void refreshLocaleResources()
    await reload()
  } catch (cause) {
    handleWriteError(
      cause,
      definitionErrors.value,
      action.value === 'create' ? ['messageKey', 'context'] : ['context'],
      cause instanceof ApiError && cause.code === 'framework.i18n.message_key_conflict'
        ? 'messageKey'
        : undefined,
    )
  } finally {
    saving.value = false
  }
}

async function saveTranslation(value: z.infer<typeof translationSchema>, confirmed = false) {
  if (!canWrite.value || saving.value || blocked.value || !detail.value) return
  const { messageKey, version: expectedVersion } = detail.value
  const { localeCode, messageText: text } = value
  translationErrors.value = {}
  saving.value = true
  success.value = ''
  feedback.value = ''
  try {
    if (!confirmed) {
      try {
        duplicates.value = await messageApi.duplicates(messageKey, localeCode, text)
      } catch (cause) {
        feedback.value = requestFeedback(cause)
        return
      }
      if (duplicates.value.length) return
    }
    detail.value = await messageApi.saveTranslation(messageKey, localeCode, text, expectedVersion)
    duplicates.value = []
    success.value = t('system.messages.translationsaved')
    void refreshLocaleResources()
    await reload()
  } catch (cause) {
    handleWriteError(
      cause,
      translationErrors.value,
      ['localeCode', 'messageText'],
      cause instanceof ApiError &&
        ['I18N_STANDARD_TRANSLATION_PLACEHOLDERS', 'framework.i18n.placeholder_mismatch'].includes(
          cause.code,
        )
        ? 'messageText'
        : undefined,
    )
  } finally {
    saving.value = false
  }
}
async function restoreStandard() {
  const record = detail.value
  const code = translation.value.localeCode
  if (!canWrite.value || !record || !code || saving.value || blocked.value) return
  saving.value = true
  feedback.value = ''
  try {
    detail.value = await messageApi.restoreTranslation(record.messageKey, code, record.version)
    selectTranslation(code)
    success.value = t('system.messages.translationsaved')
    void refreshLocaleResources()
    await reload()
  } catch (cause) {
    handleWriteError(cause, translationErrors.value, ['localeCode'])
  } finally {
    saving.value = false
    confirmingRestore.value = false
  }
}
</script>

<template>
  <EverHavenDirectoryPanel
    v-model:search="search"
    v-model:page="page"
    :title="t('navigation.messages')"
    :search-label="t(advanced ? 'system.messages.key' : 'system.messages.searchtext')"
    :can-reset="!!(search.trim() || targetSelection || advanced)"
    @reset="reset({ target: undefined, key: undefined })"
    :loading="loading"
    :error="error"
    :empty="!visible.length"
    :filtered="!!keyword"
    :can-create="canManageCatalog"
    :pages="pages"
    :total="total"
    :busy="opening || saving || needsListRefresh"
    @refresh="refresh"
    @create="open('create', undefined, $event)"
  >
    <template #filters>
      <EverHavenSelect
        :model-value="targetLocale?.localeCode"
        :aria-label="t('system.messages.targetlocale')"
        :placeholder="t('system.messages.targetlocale')"
        :options="languageOptions"
        @update:model-value="
          apply({ target: $event === defaultTarget?.localeCode ? undefined : $event })
        "
      />
      <EverHavenButton
        variant="outline"
        :aria-pressed="advanced"
        @click="apply({ key: advanced ? undefined : '1' })"
      >
        {{ t('system.messages.advanced') }}
      </EverHavenButton>
    </template>
    <VxeTable
      class="everhaven-data-table"
      :data="visible"
      :row-config="{ keyField: 'messageKey', useKey: true, isHover: true }"
      show-overflow="title"
      :max-height="tableHeight"
    >
      <VxeColumn
        v-if="advanced"
        field="messageKey"
        :title="t('system.messages.key')"
        min-width="120"
      >
        <template #default="{ row }"
          ><span class="everhaven-table-text" tabindex="0">{{ row.messageKey }}</span></template
        >
      </VxeColumn>
      <VxeColumn field="context" :title="t('system.messages.context')" min-width="120">
        <template #default="{ row }"
          ><span class="everhaven-table-text" tabindex="0">{{ row.context ?? '—' }}</span></template
        >
      </VxeColumn>
      <VxeColumn
        field="sourceText"
        :title="
          sourceLocale
            ? t('system.messages.sourcewithlocale', [sourceLocale.nativeName])
            : t('system.messages.source')
        "
        min-width="180"
      >
        <template #default="{ row }">
          {{ row.sourceText ?? t('system.messages.missingtext') }}
        </template>
      </VxeColumn>
      <VxeColumn
        field="targetText"
        :title="
          targetLocale
            ? t('system.messages.targetwithlocale', [targetLocale.nativeName])
            : t('system.messages.translation')
        "
        min-width="180"
      >
        <template #default="{ row }">
          {{ row.targetText ?? t('system.messages.missingtext') }}
        </template>
      </VxeColumn>
      <VxeColumn field="enabled" :title="t('common.enabled')" min-width="120">
        <template #default="{ row }">{{
          t(row.enabled ? 'common.enabled' : 'common.disabled')
        }}</template>
      </VxeColumn>
      <VxeColumn v-if="canWrite" :title="t('common.actions')" width="120">
        <template #default="{ row }">
          <div class="directory-row-actions">
            <EverHavenButton
              variant="ghost"
              :disabled="opening || needsListRefresh"
              @click="open('edit', row, $event)"
              >{{ t('common.edit') }}</EverHavenButton
            >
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
    :title="action ? t('system.messages.' + action) : ''"
    :description="detail?.context ?? ''"
    :close-label="t('common.close')"
    :trigger="modalTrigger"
    :busy="saving || checking"
    :busy-text="t('common.saving')"
    @close="close"
  >
    <details v-if="canManageCatalog" :key="action" :open="action === 'create'">
      <summary v-if="action === 'edit'" class="cursor-pointer">
        {{ t('system.messages.advanced') }}
      </summary>
      <summary v-else class="cursor-pointer">{{ t('system.messages.key') }}</summary>
      <form
        class="system-fields pt-3"
        novalidate
        @submit.prevent="
          !saving && !blocked && submitWithFocus($event, definitionForm.handleSubmit)
        "
      >
        <fieldset class="system-fields" :disabled="saving">
          <definitionForm.Field
            v-for="name in ['messageKey', 'context'] as const"
            :key="name"
            :name="name"
            v-slot="{ field }"
          >
            <EverHavenFormField
              :id="'message-' + name"
              :required="name === 'messageKey' && action === 'create'"
              :label="t(name === 'messageKey' ? 'system.messages.key' : 'system.messages.context')"
              :error="
                definitionErrors[name] ||
                (field.state.meta.errors[0] ? t(field.state.meta.errors[0].message) : undefined)
              "
              v-slot="{ id, invalid, describedBy }"
            >
              <component
                :is="name === 'messageKey' ? EverHavenInput : EverHavenTextarea"
                :id="id"
                :readonly="name === 'messageKey' && action === 'edit'"
                :model-value="field.state.value"
                :aria-invalid="invalid"
                :aria-describedby="describedBy"
                @blur="field.handleBlur"
                @update:model-value="
                  (value: string) => {
                    delete definitionErrors[name]
                    field.handleChange(value)
                  }
                "
              />
            </EverHavenFormField>
          </definitionForm.Field>
          <definitionForm.Field name="enabled" v-slot="{ field }">
            <div class="system-flags">
              <label
                ><input
                  type="checkbox"
                  :checked="field.state.value"
                  @change="field.handleChange(($event.target as HTMLInputElement).checked)"
                />{{ t('common.enabled') }}</label
              >
            </div>
          </definitionForm.Field>
          <div class="system-actions">
            <EverHavenButton type="submit" :loading="saving" :disabled="blocked">{{
              t('common.save')
            }}</EverHavenButton>
          </div>
        </fieldset>
      </form>
    </details>
    <details v-else-if="detail">
      <summary class="cursor-pointer">{{ t('system.messages.advanced') }}</summary>
      <p class="break-all">{{ t('system.messages.key') }} · {{ detail.messageKey }}</p>
    </details>
    <form
      v-if="detail && action === 'edit'"
      class="system-fields border-t border-border pt-4"
      novalidate
      @submit.prevent="!saving && !blocked && submitWithFocus($event, translationForm.handleSubmit)"
    >
      <div v-if="sourceLocale" class="grid gap-1">
        <p class="font-semibold">
          {{ t('system.messages.sourcewithlocale', [sourceLocale.nativeName]) }}
        </p>
        <p class="whitespace-pre-wrap break-words">
          {{
            detail.translations.find((item) => item.localeCode === sourceLocale?.localeCode)
              ?.messageText ?? t('system.messages.missingtext')
          }}
        </p>
      </div>
      <p v-if="localeError" role="alert" class="text-destructive">{{ localeError }}</p>
      <p v-else-if="!translationLocales.length">{{ t('system.messages.noLocales') }}</p>
      <fieldset v-else class="system-fields" :disabled="saving">
        <translationForm.Field name="localeCode" v-slot="{ field }">
          <EverHavenFormField
            id="translation-locale"
            :label="t('system.messages.targetlocale')"
            :error="
              translationErrors.localeCode ||
              (field.state.meta.errors[0] ? t(field.state.meta.errors[0].message) : undefined)
            "
            v-slot="{ id, invalid, describedBy }"
          >
            <EverHavenSelect
              :id="id"
              :model-value="field.state.value"
              :aria-invalid="invalid"
              :aria-describedby="describedBy"
              :disabled="saving || blocked"
              :options="languageOptions"
              @update:model-value="selectTranslation"
            />
          </EverHavenFormField>
        </translationForm.Field>
        <translationForm.Field name="messageText" v-slot="{ field }">
          <EverHavenFormField
            id="translation-text"
            required
            :label="t('system.messages.translation')"
            :error="
              translationErrors.messageText ||
              (field.state.meta.errors[0] ? t(field.state.meta.errors[0].message) : undefined)
            "
            v-slot="{ id, invalid, describedBy }"
          >
            <EverHavenTextarea
              :id="id"
              :model-value="field.state.value"
              :aria-invalid="invalid"
              :aria-describedby="describedBy"
              @blur="field.handleBlur"
              @update:model-value="
                (value) => {
                  delete translationErrors.messageText
                  field.handleChange(value)
                }
              "
            />
          </EverHavenFormField>
        </translationForm.Field>
        <p class="text-muted-foreground">{{ t('system.messages.textHint', ['{0}']) }}</p>
        <p v-if="duplicates.length" role="status" class="text-warning">
          {{ t('system.messages.duplicatetranslation', [duplicates.length]) }}
        </p>
        <details v-if="duplicates.length">
          <summary class="cursor-pointer">{{ t('system.messages.advanced') }}</summary>
          <p class="break-all">{{ duplicates.join(', ') }}</p>
        </details>
        <p v-if="confirmingRestore" role="status">{{ t('system.messages.restoreImpact') }}</p>
        <div class="system-actions">
          <EverHavenButton
            v-if="translation.localeCode"
            type="button"
            variant="outline"
            :disabled="blocked"
            @click="confirmingRestore ? restoreStandard() : (confirmingRestore = true)"
          >
            {{ t('system.messages.restoreStandard') }}
          </EverHavenButton>
          <EverHavenButton
            v-if="duplicates.length"
            variant="outline"
            :disabled="blocked"
            @click="saveTranslation(translation, true)"
            >{{ t('system.messages.continueSave') }}</EverHavenButton
          >
          <EverHavenButton
            type="submit"
            :loading="saving"
            :disabled="blocked || !translation.localeCode"
            >{{ t('system.messages.saveTranslation') }}</EverHavenButton
          >
        </div>
      </fieldset>
    </form>
    <p v-if="feedback" role="alert" class="text-destructive">{{ feedback }}</p>
    <p v-else-if="notice" role="status">{{ notice }}</p>

    <div v-if="blocked" class="system-fields">
      <EverHavenButton v-if="detail" variant="outline" :disabled="checking" @click="readLatest">
        {{ t('ux.write.readLatest') }}
      </EverHavenButton>
      <p v-if="readError" role="alert" class="text-destructive">{{ readError }}</p>
      <dl v-if="latest" class="grid gap-1 break-all">
        <dt>{{ t('ux.write.latestFields') }}</dt>
        <dd>{{ t('system.messages.key') }} · {{ latest.messageKey ?? '—' }}</dd>
        <dd>{{ t('system.messages.context') }} · {{ latest.context ?? '—' }}</dd>
        <dd>{{ t(latest.enabled ? 'common.enabled' : 'common.disabled') }}</dd>
        <dd v-if="translation.localeCode">
          {{ translation.localeCode }} ·
          {{
            latest.translations.find((item) => item.localeCode === translation.localeCode)
              ?.messageText ?? '—'
          }}
        </dd>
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
    </template>
  </EverHavenModal>
</template>
