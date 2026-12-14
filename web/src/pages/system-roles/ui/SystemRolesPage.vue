<script setup lang="ts">
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { apiRequest, needsReload, requestFeedback, type Payload } from '@/shared/api'
import { useAuthSessionStore } from '@/shared/auth'
import { useLocale } from '@/shared/i18n'
import { EverHavenButton } from '@/shared/ui'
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
const route = useRoute()
const router = useRouter()
const selected = computed(() => (typeof route.query.role === 'string' ? route.query.role : ''))
const statusOpen = ref(false)
watch(selected, () => (statusOpen.value = false))
const error = ref('')
const blocked = ref(false)
const permissionLost = ref(false)
const canUpdate = computed(() => session.can('auth:role:update'))
watch(canUpdate, (allowed) => {
  if (!allowed && statusOpen.value) permissionLost.value = true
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
const catalog = useQuery({
  queryKey: ['system-role-permission-catalog'],
  enabled: computed(() => !!selected.value),
  queryFn: ({ signal }) =>
    apiRequest('get', '/auth/admin/permissions', { signal, params: { assignableOnly: false } }),
})
const permissionNames = computed(
  () => new Map(catalog.data.value?.map(({ code, name }) => [code, name])),
)
function beginStatus() {
  error.value = ''
  blocked.value = false
  permissionLost.value = false
  editVersion.value = detail.data.value?.version ?? ''
  statusOpen.value = true
}
function select(role: Role) {
  void router.replace({ name: 'roles', query: { role: role.id } })
}
function refresh() {
  return Promise.all([
    client.invalidateQueries({ queryKey: ['system-roles'] }),
    client.invalidateQueries({ queryKey: ['system-role-detail'] }),
  ])
}
async function changeStatus() {
  if (blocked.value || permissionLost.value || !canUpdate.value || !detail.data.value) return
  statusPending.value = true
  try {
    await apiRequest('put', '/auth/admin/roles/{roleId}/enabled', {
      path: { roleId: selected.value },
      data: { enabled: !detail.data.value.enabled, version: editVersion.value },
    })
    statusOpen.value = false
    await refresh()
  } catch (cause) {
    error.value = requestFeedback(cause, true)
    blocked.value = needsReload(cause)
  } finally {
    statusPending.value = false
  }
}
async function closeAndReload() {
  statusOpen.value = false
  await refresh()
}
</script>

<template>
  <section class="grid gap-4" aria-labelledby="system-roles-title">
    <EverHavenManagementHeader title-id="system-roles-title" :title="t('navigation.roles')">
      <template #actions>
        <EverHavenButton
          v-if="session.can('auth:role:create')"
          @click="router.push({ name: 'role-create' })"
          >{{ t('system.role.create') }}</EverHavenButton
        >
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
      <div>
        <h3 class="font-medium">{{ t('system.role.permissions') }}</h3>
        <p v-if="catalog.isError.value" role="alert" class="text-destructive">
          {{ requestFeedback(catalog.error.value) }}
        </p>
        <p>
          {{
            detail.data.value.permissionCodes
              .map((code) => permissionNames.get(code) ?? code)
              .join(' · ') || '—'
          }}
        </p>
      </div>
      <div
        v-if="detail.data.value.apiManaged && session.can('auth:role:update')"
        class="flex gap-2"
      >
        <EverHavenButton
          variant="outline"
          @click="router.push({ name: 'role-edit', params: { roleId: selected } })"
          >{{ t('system.role.edit') }}</EverHavenButton
        >
        <EverHavenButton variant="outline" @click="beginStatus">{{
          t(detail.data.value.enabled ? 'common.disabled' : 'common.enabled')
        }}</EverHavenButton>
      </div>
    </section>
    <EverHavenModal
      :open="statusOpen"
      :title="t('common.status')"
      :description="detail.data.value?.name ?? ''"
      :close-label="t('common.cancel')"
      :busy="statusPending"
      @close="statusOpen = false"
    >
      <form class="grid gap-3" @submit.prevent="changeStatus">
        <p>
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
          >
            {{ t('ux.write.readLatest') }}
          </EverHavenButton>
          <EverHavenButton
            type="submit"
            :disabled="
              blocked || permissionLost || !canUpdate || statusPending || !detail.data.value
            "
          >
            {{ t('common.save') }}
          </EverHavenButton>
        </div>
      </form>
    </EverHavenModal>
  </section>
</template>
