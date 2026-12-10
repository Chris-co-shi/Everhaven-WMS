<script setup lang="ts">
import { refreshLocaleResources } from '@/shared/i18n'
import { computed, onMounted, reactive, ref } from 'vue'
import { useAuthSessionStore } from '@/shared/auth'
import { useLocale } from '@/shared/i18n'
import { needsReload, requestFeedback } from '@/shared/api'
import { EverHavenButton, EverHavenInput } from '@/shared/ui'
import { EverHavenModal } from '@/shared/ui/management'
import { localeApi, type LocaleRecord } from '../api/management'
import EverHavenDirectoryPanel from './EverHavenDirectoryPanel.vue'
import { useManagementList } from '../model/use-management-list'
import { useLocaleOptions } from '../model/use-locale-options'
import './system-i18n.css'

const { t } = useLocale()
const session = useAuthSessionStore()
const canWrite = computed(() => session.can('i18n:locale:write'))
const { visible, search, page, pages, loading, error, reload } = useManagementList(localeApi.page)
const { localeError, loadLocales } = useLocaleOptions()
const action = ref<'create' | 'edit' | 'delete'>()
const target = ref<LocaleRecord>()
const opening = ref(false)
const modalTrigger = ref<HTMLElement>()
const saving = ref(false)
const blocked = ref(false)
const needsListRefresh = ref(false)
const feedback = ref('')
const notice = ref('')
const form = reactive({
  localeCode: '',
  displayName: '',
  nativeName: '',
  enabled: true,
  defaultLocale: false,
  sortOrder: 0,
})

async function refresh() {
  const [loaded] = await Promise.all([reload(), loadLocales()])
  if (loaded) {
    needsListRefresh.value = false
  }
}

onMounted(refresh)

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
    Object.assign(
      form,
      target.value ?? {
        localeCode: '',
        displayName: '',
        nativeName: '',
        enabled: true,
        defaultLocale: false,
        sortOrder: 0,
      },
    )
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

async function submit() {
  if (!canWrite.value || saving.value || blocked.value || !action.value) return
  saving.value = true
  feedback.value = ''
  const current = action.value
  const { localeCode, displayName, nativeName, enabled, defaultLocale, sortOrder } = form
  try {
    if (current === 'delete' && target.value) {
      await localeApi.delete(target.value.id, target.value.version)
    } else {
      const fields = { displayName, nativeName, enabled, defaultLocale, sortOrder }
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
    feedback.value = requestFeedback(cause, true)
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
    :error="error || localeError"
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
          <th>{{ t('system.locales.code') }}</th>
          <th>{{ t('system.locales.name') }}</th>
          <th>{{ t('system.locales.nativeName') }}</th>
          <th>{{ t('common.enabled') }}</th>
          <th>{{ t('system.locales.default') }}</th>
          <th>{{ t('system.locales.order') }}</th>
          <th v-if="canWrite">{{ t('common.actions') }}</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="row in visible" :key="row.id">
          <td class="font-mono">{{ row.localeCode }}</td>
          <td>{{ row.displayName }}</td>
          <td>{{ row.nativeName }}</td>
          <td>{{ t(row.enabled ? 'common.enabled' : 'common.disabled') }}</td>
          <td>{{ row.defaultLocale ? t('system.locales.default') : '—' }}</td>
          <td>{{ row.sortOrder }}</td>
          <td v-if="canWrite">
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
    <form id="locale-editor-form" class="system-fields" @submit.prevent="submit">
      <template v-if="action !== 'delete'">
        <label
          >{{ t('system.locales.code')
          }}<EverHavenInput
            v-model="form.localeCode"
            :readonly="action === 'edit'"
            :maxlength="35"
            required
        /></label>
        <label
          >{{ t('system.locales.name') }}<EverHavenInput v-model="form.displayName" required
        /></label>
        <label
          >{{ t('system.locales.nativeName') }}<EverHavenInput v-model="form.nativeName" required
        /></label>
        <label
          >{{ t('system.locales.order')
          }}<input
            v-model.number="form.sortOrder"
            class="everhaven-ui-input"
            type="number"
            step="1"
            required
        /></label>
        <div class="system-flags">
          <label
            ><input v-model="form.enabled" type="checkbox" :disabled="form.defaultLocale" />{{
              t('common.enabled')
            }}</label
          >
          <label
            ><input
              v-model="form.defaultLocale"
              type="checkbox"
              :disabled="target?.defaultLocale || !form.enabled"
            />{{ t('system.locales.default') }}</label
          >
        </div>
      </template>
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
