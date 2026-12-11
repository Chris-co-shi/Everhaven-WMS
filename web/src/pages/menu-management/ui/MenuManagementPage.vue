<script setup lang="ts">
import { computed, ref } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { apiRequest, needsReload, reloadSessionContext, requestFeedback } from '@/shared/api'
import type { Input, Payload } from '@/shared/api'
import { useAuthSessionStore } from '@/shared/auth'
import { useLocale } from '@/shared/i18n'
import { EverHavenButton, EverHavenInput } from '@/shared/ui'
import {
  EverHavenListSurface,
  EverHavenManagementHeader,
  EverHavenModal,
} from '@/shared/ui/management'
import './menu-management.css'

type Menu = Payload<'get', '/auth/admin/menus'>[number]
type Draft = Input<'post', '/auth/admin/menus'>

const { t } = useLocale()
const session = useAuthSessionStore()
const canManage = computed(() => session.can('system:menu:manage'))
const {
  data: menus,
  error,
  isFetching,
  refetch,
} = useQuery({
  queryKey: ['menu-management'],
  enabled: canManage,
  queryFn: ({ signal }) => apiRequest('get', '/auth/admin/menus', { signal }),
})
const byId = computed(() => new Map(menus.value?.map((row) => [row.id, row])))
const draft = ref<Draft>()
const target = ref<Menu>()
const saving = ref(false)
const blocked = ref(false)
const notice = ref('')
const feedback = ref('')

const routes = [
  'system',
  'languages',
  'messages',
  'menus',
  'preferences-defaults',
  'uom-categories',
]
const icons = ['grid', 'folder', 'languages', 'messages', 'menu']
const groups = computed(() =>
  (menus.value ?? []).filter((row) => {
    if (row.type !== 'GROUP') return false
    for (let ancestor: Menu | undefined = row; ancestor;) {
      if (ancestor.id === target.value?.id) return false
      ancestor = ancestor.parentId ? byId.value.get(ancestor.parentId) : undefined
    }
    return true
  }),
)

function open(row?: Menu) {
  if (!canManage.value || blocked.value) return
  target.value = row
  feedback.value = ''
  draft.value = row
    ? {
        code: row.code,
        type: row.type,
        parentId: row.parentId,
        messageKey: row.messageKey,
        routeName: row.routeName ?? '',
        icon: row.icon,
        sortOrder: row.sortOrder,
        permissionCode: row.permissionCode,
        enabled: row.enabled,
        visible: row.visible,
      }
    : {
        code: '',
        type: 'PAGE',
        messageKey: '',
        sortOrder: 0,
        enabled: true,
        visible: true,
        parentId: null,
        routeName: '',
        icon: null,
        permissionCode: null,
      }
}

async function refresh() {
  const result = await refetch()
  if (result.isSuccess) {
    blocked.value = false
    notice.value = ''
  }
}

async function save() {
  if (!draft.value || saving.value || blocked.value || !canManage.value) return
  const data = {
    ...draft.value,
    messageKey: draft.value.messageKey.trim(),
    routeName: draft.value.type === 'PAGE' ? draft.value.routeName || null : null,
    permissionCode: draft.value.permissionCode?.trim() || null,
  }
  saving.value = true
  feedback.value = notice.value = ''
  try {
    if (target.value)
      await apiRequest('put', '/auth/admin/menus/{id}', {
        path: { id: target.value.id },
        data: { ...data, version: target.value.version },
      })
    else await apiRequest('post', '/auth/admin/menus', { data })
    draft.value = undefined
    notice.value = t('common.saved')
    await Promise.all([refetch(), reloadSessionContext()])
  } catch (cause) {
    blocked.value = needsReload(cause)
    const message = requestFeedback(cause, Boolean(draft.value))
    if (draft.value) feedback.value = message
    else notice.value = message
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <section aria-labelledby="menu-management-title">
    <EverHavenManagementHeader title-id="menu-management-title" :title="t('navigation.menus')">
      <template #actions>
        <EverHavenButton variant="outline" :disabled="isFetching || saving" @click="refresh">
          {{ t('common.refresh') }}
        </EverHavenButton>
        <EverHavenButton
          v-if="canManage"
          :disabled="isFetching || blocked || Boolean(error)"
          @click="open()"
        >
          {{ t('menu.create') }}
        </EverHavenButton>
      </template>
    </EverHavenManagementHeader>
    <p v-if="notice" class="mb-3" role="status">{{ notice }}</p>
    <p v-if="error" class="mb-3 text-destructive" role="alert">{{ requestFeedback(error) }}</p>
    <EverHavenListSurface :loading="isFetching" :loading-text="t('system.common.loading')">
      <table class="menu-management-table">
        <thead>
          <tr>
            <th>{{ t('menu.title') }}</th>
            <th>{{ t('menu.code') }}</th>
            <th>{{ t('menu.parent') }}</th>
            <th>{{ t('menu.route') }}</th>
            <th>{{ t('menu.order') }}</th>
            <th>{{ t('menu.state') }}</th>
            <th>{{ t('common.actions') }}</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in menus" :key="row.id">
            <td>{{ t(row.messageKey) }}</td>
            <td>{{ row.code }}</td>
            <td>{{ row.parentId ? (byId.get(row.parentId)?.code ?? '—') : '—' }}</td>
            <td>{{ row.routeName ?? '—' }}</td>
            <td>{{ row.sortOrder }}</td>
            <td>
              {{ t(row.enabled ? 'common.enabled' : 'common.disabled') }}
              · {{ t(row.visible ? 'menu.visible' : 'menu.hidden') }}
            </td>
            <td>
              <EverHavenButton
                v-if="canManage"
                variant="ghost"
                :aria-label="t('menu.edit') + ' ' + row.code"
                :disabled="blocked || isFetching || saving || Boolean(error)"
                @click="open(row)"
              >
                {{ t('menu.edit') }}
              </EverHavenButton>
            </td>
          </tr>
          <tr v-if="!menus?.length && !isFetching && !error">
            <td colspan="7">{{ t('system.common.noresults') }}</td>
          </tr>
        </tbody>
      </table>
    </EverHavenListSurface>

    <EverHavenModal
      :open="Boolean(draft)"
      :title="t(target ? 'menu.edit' : 'menu.create')"
      :description="t('menu.messagehelp')"
      :close-label="t('common.close')"
      :busy="saving"
      :busy-text="t('system.common.loading')"
      @close="draft = undefined"
    >
      <form v-if="draft" id="menu-editor" class="menu-editor" @submit.prevent="save">
        <label>
          {{ t('menu.code') }}
          <EverHavenInput
            v-model="draft.code"
            required
            :readonly="Boolean(target)"
            :max-length="64"
            pattern="[A-Za-z][A-Za-z0-9_\-]{0,63}"
          />
        </label>
        <label>
          {{ t('menu.messagekey') }}
          <EverHavenInput v-model="draft.messageKey" required />
        </label>
        <label>
          {{ t('menu.type') }}
          <select v-model="draft.type" class="everhaven-ui-select">
            <option value="GROUP">{{ t('menu.group') }}</option>
            <option value="PAGE">{{ t('menu.page') }}</option>
          </select>
        </label>
        <label>
          {{ t('menu.parent') }}
          <select v-model="draft.parentId" class="everhaven-ui-select">
            <option :value="null">{{ t('menu.root') }}</option>
            <option v-for="group in groups" :key="group.id" :value="group.id">
              {{ t(group.messageKey) }} ({{ group.code }})
            </option>
          </select>
        </label>
        <label v-if="draft.type === 'PAGE'">
          {{ t('menu.route') }}
          <select v-model="draft.routeName" class="everhaven-ui-select" required>
            <option disabled value="">—</option>
            <option v-for="routeName in routes" :key="routeName" :value="routeName">
              {{ t('navigation.' + routeName) }}
            </option>
          </select>
        </label>
        <label>
          {{ t('menu.icon') }}
          <select v-model="draft.icon" class="everhaven-ui-select">
            <option :value="null">—</option>
            <option v-for="icon in icons" :key="icon" :value="icon">{{ icon }}</option>
          </select>
        </label>
        <label>
          {{ t('menu.order') }}
          <input
            v-model.number="draft.sortOrder"
            class="everhaven-ui-input"
            type="number"
            required
          />
        </label>
        <label>
          {{ t('menu.permission') }}
          <EverHavenInput
            :model-value="draft.permissionCode ?? ''"
            @update:model-value="(value) => draft && (draft.permissionCode = value)"
          />
        </label>
        <label class="menu-editor__check">
          <input v-model="draft.enabled" type="checkbox" /> {{ t('common.enabled') }}
        </label>
        <label class="menu-editor__check">
          <input v-model="draft.visible" type="checkbox" /> {{ t('menu.visible') }}
        </label>
        <p v-if="feedback" class="menu-editor__feedback text-destructive" role="alert">
          {{ feedback }}
        </p>
      </form>
      <template #footer>
        <EverHavenButton variant="outline" :disabled="saving" @click="draft = undefined">
          {{ t('common.cancel') }}
        </EverHavenButton>
        <EverHavenButton
          form="menu-editor"
          type="submit"
          :disabled="saving || blocked || !canManage"
        >
          {{ t('common.save') }}
        </EverHavenButton>
      </template>
    </EverHavenModal>
  </section>
</template>
