<script setup lang="ts">
import { refreshLocaleResources } from '@/shared/i18n'
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useAuthSessionStore } from '@/shared/auth'
import { useLocale } from '@/shared/i18n'
import { needsReload, requestFeedback } from '@/shared/api'
import { EverHavenButton, EverHavenInput, EverHavenTextarea } from '@/shared/ui'
import { EverHavenModal } from '@/shared/ui/management'
import { messageApi, type MessageDetail, type MessageSummary } from '../api/management'
import EverHavenDirectoryPanel from './EverHavenDirectoryPanel.vue'
import { useManagementList } from '../model/use-management-list'
import { useLocaleOptions } from '../model/use-locale-options'
import './system-i18n.css'

const { t } = useLocale()
const session = useAuthSessionStore()
const canWrite = computed(() => session.can('i18n:message:write'))
const { visible, search, page, pages, loading, error, reload } = useManagementList(messageApi.page)
const { locales, localeError, loadLocales } = useLocaleOptions()
const enabledLocales = computed(() =>
  locales.value.filter((item) => item.enabled).sort((a, b) => a.sortOrder - b.sortOrder),
)
const action = ref<'create' | 'edit'>()
const detail = ref<MessageDetail>()
const opening = ref(false)
const modalTrigger = ref<HTMLElement>()
const saving = ref(false)
const blocked = ref(false)
const needsListRefresh = ref(false)
const feedback = ref('')
const notice = ref('')
const form = reactive({ messageKey: '', context: '', enabled: true })
const translation = reactive({ localeCode: '', text: '' })
const duplicates = ref<string[]>([])
const version = computed(() => detail.value?.version)

watch(
  () => translation.localeCode,
  (code) => {
    duplicates.value = []
    translation.text =
      detail.value?.translations.find((item) => item.localeCode === code)?.messageText ?? ''
  },
)
watch(
  () => translation.text,
  () => {
    duplicates.value = []
  },
)

async function refresh() {
  const [messagesLoaded] = await Promise.all([reload(), loadLocales()])
  if (messagesLoaded) needsListRefresh.value = false
}

onMounted(refresh)

async function open(next: 'create' | 'edit', row: MessageSummary | undefined, event: MouseEvent) {
  if (!canWrite.value || opening.value || needsListRefresh.value) return
  modalTrigger.value = event.currentTarget instanceof HTMLElement ? event.currentTarget : undefined
  opening.value = true
  feedback.value = notice.value = ''
  blocked.value = false
  duplicates.value = []
  try {
    detail.value = row ? await messageApi.get(row.messageKey) : undefined
    const snapshot = detail.value
    Object.assign(form, {
      messageKey: snapshot?.messageKey ?? '',
      context: snapshot?.context ?? '',
      enabled: snapshot?.enabled ?? true,
    })
    translation.localeCode =
      enabledLocales.value.find((item) => item.defaultLocale)?.localeCode ??
      enabledLocales.value[0]?.localeCode ??
      ''
    translation.text =
      snapshot?.translations.find((item) => item.localeCode === translation.localeCode)
        ?.messageText ?? ''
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

function handleWriteError(cause: unknown) {
  blocked.value = needsReload(cause)
  needsListRefresh.value = blocked.value
  feedback.value = requestFeedback(cause, true)
}

async function saveDefinition() {
  if (!canWrite.value || saving.value || blocked.value || !action.value) return
  saving.value = true
  feedback.value = ''
  try {
    const fields = { context: form.context || null, enabled: form.enabled }
    if (action.value === 'create') {
      // 按 Framework 规则只做小写化，空白或非法字符由输入约束及服务端拒绝。
      detail.value = await messageApi.create({
        ...fields,
        messageKey: form.messageKey.toLowerCase(),
      })
      form.messageKey = detail.value.messageKey
      action.value = 'edit'
    } else if (detail.value) {
      detail.value = await messageApi.update(detail.value.messageKey, detail.value.version, fields)
    }
    notice.value = t('common.saved')
    void refreshLocaleResources()
    await reload()
  } catch (cause) {
    handleWriteError(cause)
  } finally {
    saving.value = false
  }
}

async function saveTranslation(confirmed = false) {
  if (!canWrite.value || saving.value || blocked.value || !detail.value || !translation.localeCode)
    return
  const { messageKey, version: expectedVersion } = detail.value
  const { localeCode, text } = translation
  const hasControlCharacter = [...text].some((character) => {
    const code = character.charCodeAt(0)
    return code < 32 || (code >= 127 && code <= 159)
  })
  if (!text.trim() || hasControlCharacter) {
    feedback.value = t('common.invalidInput')
    return
  }
  saving.value = true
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
    notice.value = t('common.saved')
    void refreshLocaleResources()
    await reload()
  } catch (cause) {
    handleWriteError(cause)
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <EverHavenDirectoryPanel
    v-model:search="search"
    v-model:page="page"
    :title="t('navigation.messages')"
    :loading="loading"
    :error="error"
    :empty="!visible.length"
    :can-create="canWrite"
    :pages="pages"
    :busy="opening || saving || needsListRefresh"
    @refresh="refresh"
    @create="open('create', undefined, $event)"
  >
    <table class="system-table">
      <thead>
        <tr>
          <th>{{ t('system.messages.key') }}</th>
          <th>{{ t('system.messages.context') }}</th>
          <th>{{ t('common.enabled') }}</th>
          <th>{{ t('common.version') }}</th>
          <th v-if="canWrite">{{ t('common.actions') }}</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="row in visible" :key="row.messageKey">
          <td class="font-mono">{{ row.messageKey }}</td>
          <td>{{ row.context ?? '—' }}</td>
          <td>{{ t(row.enabled ? 'common.enabled' : 'common.disabled') }}</td>
          <td>{{ row.version }}</td>
          <td v-if="canWrite">
            <EverHavenButton
              variant="outline"
              :disabled="opening || needsListRefresh"
              @click="open('edit', row, $event)"
              >{{ t('common.edit') }}</EverHavenButton
            >
          </td>
        </tr>
      </tbody>
    </table>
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
    :title="action ? t('system.messages.' + action) : ''"
    :description="t('system.messages.keyHint')"
    :close-label="t('common.close')"
    :trigger="modalTrigger"
    :busy="saving"
    :busy-text="t('common.saving')"
    @close="close"
  >
    <form class="system-fields" @submit.prevent="saveDefinition">
      <fieldset class="system-fields" :disabled="saving">
        <label
          >{{ t('system.messages.key') }}
          <EverHavenInput
            v-model="form.messageKey"
            :readonly="action === 'edit'"
            :maxlength="160"
            pattern="[A-Za-z][A-Za-z0-9]*(?:[._\x2d][A-Za-z0-9]+)*"
            required
          />
        </label>
        <label
          >{{ t('system.messages.context')
          }}<EverHavenTextarea v-model="form.context" :maxlength="1000"
        /></label>
        <div class="system-flags">
          <label><input v-model="form.enabled" type="checkbox" />{{ t('common.enabled') }}</label>
        </div>
        <div class="system-actions">
          <span v-if="version !== undefined" class="mr-auto"
            >{{ t('common.version') }} {{ version }}</span
          >
          <EverHavenButton type="submit" :loading="saving" :disabled="blocked">{{
            t('common.save')
          }}</EverHavenButton>
        </div>
      </fieldset>
    </form>
    <form
      v-if="detail && action === 'edit'"
      class="system-fields border-t border-border pt-4"
      @submit.prevent="saveTranslation()"
    >
      <h2 class="text-section-title font-semibold">{{ t('system.messages.translations') }}</h2>
      <p v-if="localeError" role="alert" class="text-destructive">{{ localeError }}</p>
      <p v-else-if="!enabledLocales.length">{{ t('system.messages.noLocales') }}</p>
      <fieldset v-else class="system-fields" :disabled="saving">
        <label
          >{{ t('system.messages.selectLocale') }}
          <select v-model="translation.localeCode" class="everhaven-ui-select" required>
            <option
              v-for="option in enabledLocales"
              :key="option.localeCode"
              :value="option.localeCode"
            >
              {{ option.nativeName }} ({{ option.localeCode }})
            </option>
          </select>
        </label>
        <label
          >{{ t('system.messages.translation')
          }}<EverHavenInput v-model="translation.text" :maxlength="4096" required
        /></label>
        <p class="text-muted-foreground">{{ t('system.messages.textHint', ['{0}']) }}</p>
        <p v-if="duplicates.length" role="status" class="text-warning">
          {{ t('system.messages.duplicates', [duplicates.join(', ')]) }}
        </p>
        <div class="system-actions">
          <EverHavenButton
            v-if="duplicates.length"
            variant="outline"
            :disabled="blocked"
            @click="saveTranslation(true)"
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
    <template #footer>
      <EverHavenButton variant="outline" :disabled="saving" @click="close">{{
        t('common.close')
      }}</EverHavenButton>
    </template>
  </EverHavenModal>
</template>
