<script setup lang="ts">
import { useForm } from '@tanstack/vue-form'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { computed, ref, watch } from 'vue'
import { apiRequest, needsReload, requestFeedback, type Payload } from '@/shared/api'
import { useAuthSessionStore } from '@/shared/auth'
import { useLocale } from '@/shared/i18n'
import { EverHavenButton, EverHavenCheckbox, EverHavenFormField, EverHavenInput } from '@/shared/ui'
import { VxeColumn, VxeTable } from '@/shared/ui/data-table'
import {
  EverHavenListSurface,
  EverHavenManagementHeader,
  EverHavenModal,
} from '@/shared/ui/management'

type Role = Payload<'get', '/auth/admin/roles'>[number]
const { t } = useLocale()
const session = useAuthSessionStore()
const client = useQueryClient()
const selected = ref('')
const modal = ref<'create' | 'edit' | 'status'>()
const error = ref('')
const blocked = ref(false)
const permissionLost = ref(false)
const writeAllowed = computed(
  () =>
    !!modal.value &&
    session.can(modal.value === 'create' ? 'auth:role:create' : 'auth:role:update'),
)
watch(writeAllowed, (allowed) => {
  if (!allowed && modal.value) permissionLost.value = true
})
const statusPending = ref(false)
const editVersion = ref('')
const roles = useQuery({
  queryKey: ['system-roles'],
  queryFn: ({ signal }) => apiRequest('get', '/auth/admin/roles', { signal }),
})
const detail = useQuery({
  queryKey: computed(() => ['system-role-detail', selected.value]),
  enabled: computed(() => !!selected.value),
  queryFn: ({ signal }) =>
    apiRequest('get', '/auth/admin/roles/{roleId}', { signal, path: { roleId: selected.value } }),
})
const permissions = useQuery({
  queryKey: ['system-role-assignable-permissions'],
  queryFn: ({ signal }) => apiRequest('get', '/auth/admin/permissions', { signal }),
})
const defaults = { code: '', name: '', permissionCodes: [] as string[] }
const form = useForm({
  defaultValues: defaults,
  onSubmit: async ({ value }) => {
    if (blocked.value || permissionLost.value || !writeAllowed.value) return
    error.value = ''
    try {
      if (modal.value === 'create') {
        const created = await apiRequest('post', '/auth/admin/roles', { data: value })
        selected.value = created.id
      } else {
        await apiRequest('put', '/auth/admin/roles/{roleId}', {
          path: { roleId: selected.value },
          data: {
            name: value.name,
            permissionCodes: value.permissionCodes,
            version: editVersion.value,
          },
        })
      }
      modal.value = undefined
      await refresh()
    } catch (cause) {
      blocked.value = needsReload(cause)
      error.value = requestFeedback(cause, true)
    }
  },
})
const draft = form.useStore((state) => state.values)
const pending = form.useStore((state) => state.isSubmitting)
const roleTitle = computed(() =>
  t(
    modal.value === 'create'
      ? 'system.role.create'
      : modal.value === 'edit'
        ? 'system.role.edit'
        : 'common.status',
  ),
)
function begin(action: NonNullable<typeof modal.value>) {
  error.value = ''
  blocked.value = false
  permissionLost.value = false
  const current = detail.data.value
  editVersion.value = current?.version ?? ''
  form.reset(
    action === 'edit' && current
      ? {
          code: current.code,
          name: current.name,
          permissionCodes: [...current.permissionCodes],
        }
      : defaults,
  )
  modal.value = action
}
function select(role: Role) {
  selected.value = role.id
}
function togglePermission(code: string, selected: boolean) {
  form.setFieldValue(
    'permissionCodes',
    selected
      ? [...draft.value.permissionCodes, code]
      : draft.value.permissionCodes.filter((value) => value !== code),
  )
}
function refresh() {
  return Promise.all([
    client.invalidateQueries({ queryKey: ['system-roles'] }),
    client.invalidateQueries({ queryKey: ['system-role-detail'] }),
  ])
}
async function changeStatus() {
  if (blocked.value || permissionLost.value || !writeAllowed.value || !detail.data.value) return
  statusPending.value = true
  try {
    await apiRequest('put', '/auth/admin/roles/{roleId}/enabled', {
      path: { roleId: selected.value },
      data: { enabled: !detail.data.value.enabled, version: editVersion.value },
    })
    modal.value = undefined
    await refresh()
  } catch (cause) {
    error.value = requestFeedback(cause, true)
    blocked.value = needsReload(cause)
  } finally {
    statusPending.value = false
  }
}
async function closeAndReload() {
  modal.value = undefined
  await refresh()
}
</script>

<template>
  <section class="grid gap-4" aria-labelledby="system-roles-title">
    <EverHavenManagementHeader title-id="system-roles-title" :title="t('navigation.roles')">
      <template #actions>
        <EverHavenButton v-if="session.can('auth:role:create')" @click="begin('create')">{{
          t('system.role.create')
        }}</EverHavenButton>
      </template>
    </EverHavenManagementHeader>
    <EverHavenListSurface :loading="roles.isFetching.value" :loading-text="t('common.loading')">
      <p v-if="roles.isError.value" role="alert">{{ requestFeedback(roles.error.value) }}</p>
      <VxeTable
        v-else
        class="everhaven-data-table"
        :data="roles.data.value ?? []"
        :row-config="{ keyField: 'id', useKey: true }"
      >
        <VxeColumn field="name" :title="t('system.role.name')" min-width="150">
          <template #default="{ row }"
            ><EverHavenButton variant="ghost" @click="select(row)">{{
              row.name
            }}</EverHavenButton></template
          >
        </VxeColumn>
        <VxeColumn field="code" :title="t('system.role.code')" min-width="180" />
        <VxeColumn :title="t('common.status')" min-width="120">
          <template #default="{ row }">{{
            t(row.enabled ? 'common.enabled' : 'common.disabled')
          }}</template>
        </VxeColumn>
      </VxeTable>
    </EverHavenListSurface>
    <p v-if="detail.isError.value" role="alert">{{ requestFeedback(detail.error.value) }}</p>
    <section v-else-if="detail.data.value" class="grid gap-3 rounded-lg border bg-card p-5">
      <h2 class="text-lg font-semibold">{{ detail.data.value.name }}</h2>
      <p v-if="!detail.data.value.apiManaged">{{ t('system.role.builtin') }}</p>
      <p>{{ detail.data.value.permissionCodes.join(' · ') || '—' }}</p>
      <div
        v-if="detail.data.value.apiManaged && session.can('auth:role:update')"
        class="flex gap-2"
      >
        <EverHavenButton variant="outline" @click="begin('edit')">{{
          t('system.role.edit')
        }}</EverHavenButton>
        <EverHavenButton variant="outline" @click="begin('status')">{{
          t(detail.data.value.enabled ? 'common.disabled' : 'common.enabled')
        }}</EverHavenButton>
      </div>
    </section>
    <EverHavenModal
      :open="!!modal"
      :title="roleTitle"
      :description="detail.data.value?.name ?? ''"
      :close-label="t('common.cancel')"
      :busy="pending || statusPending"
      @close="modal = undefined"
    >
      <form
        class="grid gap-3"
        @submit.prevent="modal === 'status' ? changeStatus() : form.handleSubmit()"
      >
        <template v-if="modal !== 'status'">
          <EverHavenFormField id="role-code" :label="t('system.role.code')" required>
            <EverHavenInput
              id="role-code"
              :model-value="draft.code"
              :readonly="modal !== 'create'"
              @update:model-value="form.setFieldValue('code', $event)"
            />
          </EverHavenFormField>
          <EverHavenFormField id="role-name" :label="t('system.role.name')" required>
            <EverHavenInput
              id="role-name"
              :model-value="draft.name"
              @update:model-value="form.setFieldValue('name', $event)"
            />
          </EverHavenFormField>
          <fieldset class="grid gap-2">
            <legend>{{ t('system.account.permissions') }}</legend>
            <label
              v-for="permission in permissions.data.value"
              :key="permission.code"
              class="flex items-center gap-2"
            >
              <EverHavenCheckbox
                :model-value="draft.permissionCodes.includes(permission.code)"
                @update:model-value="togglePermission(permission.code, $event === true)"
              />
              {{ permission.name }}
            </label>
            <p v-if="permissions.isError.value" role="alert">
              {{ requestFeedback(permissions.error.value) }}
            </p>
          </fieldset>
        </template>
        <p v-else>
          {{ t(detail.data.value?.enabled ? 'common.disabled' : 'common.enabled') }} ·
          {{ detail.data.value?.name }}
        </p>
        <p v-if="permissionLost" role="alert">{{ t('system.write.permissionlost') }}</p>
        <p v-else-if="error" role="alert">{{ error }}</p>
        <div class="flex gap-2">
          <EverHavenButton
            v-if="blocked && !permissionLost"
            variant="outline"
            @click="closeAndReload"
            >{{ t('ux.write.readLatest') }}</EverHavenButton
          >
          <EverHavenButton
            type="submit"
            :disabled="
              blocked ||
              permissionLost ||
              !writeAllowed ||
              pending ||
              statusPending ||
              (modal !== 'status' &&
                (!draft.name.trim() ||
                  !draft.code.trim() ||
                  (modal === 'create' && !draft.permissionCodes.length)))
            "
          >
            {{ t('common.save') }}
          </EverHavenButton>
        </div>
      </form>
    </EverHavenModal>
  </section>
</template>
