<script setup lang="ts">
import { useForm } from '@tanstack/vue-form'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { computed, ref, watch } from 'vue'
import {
  ApiError,
  apiRequest,
  formFeedback,
  needsReload,
  requestFeedback,
  type Payload,
} from '@/shared/api'
import { useAuthSessionStore } from '@/shared/auth'
import { useLocale } from '@/shared/i18n'
import {
  EverHavenButton,
  EverHavenFormField,
  EverHavenInput,
  EverHavenSelect,
  submitWithFocus,
} from '@/shared/ui'
import { VxeColumn, VxeTable } from '@/shared/ui/data-table'
import {
  EverHavenCrudPagination,
  EverHavenCrudSearch,
  EverHavenListFilters,
  EverHavenListSurface,
  EverHavenManagementHeader,
  EverHavenModal,
  useListQuery,
} from '@/shared/ui/management'

type User = Payload<'get', '/auth/admin/users/{id}'>
type Role = Payload<'get', '/auth/admin/roles'>[number]
const { t, locale } = useLocale()
const auth = useAuthSessionStore()
const client = useQueryClient()
const { search, keyword, page, filterValue, apply, reset } = useListQuery()
const status = computed(() => filterValue('status'))
const statusOptions = computed(() => [
  { value: '', label: t('ux.list.allstatuses') },
  { value: 'enabled', label: t('common.enabled') },
  { value: 'disabled', label: t('common.disabled') },
  { value: 'pending', label: t('system.account.pending') },
])
const targetId = ref('')
const mode = ref<'create' | 'edit' | 'reset' | 'enable' | 'disable'>()
const version = ref('')
const error = ref('')
const blocked = ref(false)
const statePending = ref(false)
const roleId = ref('')
const roleChange = ref<'grant' | 'revoke'>()
const roleFeedback = ref('')
const rolePending = ref(false)
const permissionLost = ref(false)
const rolePermissionLost = ref(false)
const writeAllowed = computed(() => {
  if (!mode.value) return false
  if (mode.value === 'reset') return auth.can('auth:user:reset-password')
  if (mode.value === 'enable' || mode.value === 'disable') return auth.can('auth:user:set-enabled')
  return auth.can('auth:user:manage')
})
const canGrant = computed(() => auth.can('auth:role:grant'))
const users = useQuery({
  queryKey: computed(() => ['system-users', keyword.value, status.value, page.value] as const),
  queryFn: ({ queryKey: [, keyword, status, page], signal }) =>
    apiRequest('post', '/auth/admin/users/page', {
      signal,
      data: {
        pageNo: page,
        pageSize: 20,
        params: {
          keyword,
          enabled: status ? status !== 'disabled' : undefined,
          mustChangePassword:
            status === 'pending' ? true : status === 'enabled' ? false : undefined,
        },
      },
    }),
})
const detail = useQuery({
  queryKey: computed(() => ['system-user', targetId.value]),
  enabled: computed(() => !!targetId.value),
  queryFn: ({ signal }) =>
    apiRequest('get', '/auth/admin/users/{id}', { signal, path: { id: targetId.value } }),
})
const roleQueriesEnabled = computed(() => !!targetId.value && auth.can('auth:role:read'))
const roles = useQuery({
  queryKey: ['system-roles'],
  enabled: roleQueriesEnabled,
  queryFn: ({ signal }) => apiRequest('get', '/auth/admin/roles', { signal }),
})
const assigned = useQuery({
  queryKey: computed(() => ['system-user-roles', targetId.value]),
  enabled: roleQueriesEnabled,
  queryFn: ({ signal }) =>
    apiRequest('get', '/auth/admin/users/{userId}/roles', {
      signal,
      path: { userId: targetId.value },
    }),
})
const effective = useQuery({
  queryKey: computed(() => ['system-user-permissions', targetId.value]),
  enabled: roleQueriesEnabled,
  queryFn: ({ signal }) =>
    apiRequest('get', '/auth/admin/users/{userId}/effective-permissions', {
      signal,
      path: { userId: targetId.value },
    }),
})
const selectedRole = computed(() => roles.data.value?.find((role) => role.id === roleId.value))
const grantOptions = computed(
  () =>
    roles.data.value
      ?.filter((role) => {
        const current = auth.context
        const selected = detail.data.value
        const eligible =
          role.apiManaged ||
          (role.code === 'SYSTEM_ADMIN' &&
            current?.roles.includes('SYSTEM_ADMIN') &&
            selected?.enabled &&
            !selected.mustChangePassword &&
            selected.id !== current.id)
        return (
          role.enabled &&
          eligible &&
          !assigned.data.value?.some((currentRole) => currentRole.id === role.id)
        )
      })
      .map((role) => ({ value: role.id, label: role.name })) ?? [],
)
const roleDetail = useQuery({
  queryKey: computed(() => ['system-role-detail', roleId.value]),
  enabled: computed(() => !!roleChange.value && !!roleId.value && auth.can('auth:role:read')),
  queryFn: ({ signal }) =>
    apiRequest('get', '/auth/admin/roles/{roleId}', { signal, path: { roleId: roleId.value } }),
})
const defaults = {
  username: '',
  displayName: '',
  employeeNumber: '',
  email: '',
  note: '',
  password: '',
}
const fields = ['displayName', 'employeeNumber', 'email', 'note'] as const
const createFields = ['username', ...fields, 'password'] as const
type UserField = (typeof createFields)[number]
const fieldErrors = ref<Partial<Record<UserField, string>>>({})
const form = useForm({
  defaultValues: defaults,
  onSubmit: async ({ value }) => {
    if (blocked.value || permissionLost.value || !writeAllowed.value) return
    error.value = ''
    fieldErrors.value = {}
    const required = t('common.required')
    if (mode.value === 'create' && !value.username.trim()) fieldErrors.value.username = required
    if ((mode.value === 'create' || mode.value === 'edit') && !value.displayName.trim())
      fieldErrors.value.displayName = required
    if ((mode.value === 'create' || mode.value === 'reset') && !value.password)
      fieldErrors.value.password = required
    if (Object.keys(fieldErrors.value).length) return
    try {
      if (mode.value === 'create') {
        const created = await apiRequest('post', '/auth/admin/users', { data: value })
        targetId.value = created.id
      } else if (mode.value === 'edit') {
        const { displayName, employeeNumber, email, note } = value
        await apiRequest('put', '/auth/admin/users/{id}/profile', {
          path: { id: targetId.value },
          data: { version: version.value, displayName, employeeNumber, email, note },
        })
      } else if (mode.value === 'reset') {
        await apiRequest('post', '/auth/admin/users/{id}/password-reset', {
          path: { id: targetId.value },
          data: { newPassword: value.password },
        })
      }
      close()
      await refresh()
    } catch (cause) {
      blocked.value = needsReload(cause)
      const activeFields: readonly UserField[] =
        mode.value === 'create' ? createFields : mode.value === 'edit' ? fields : ['password']
      const feedback = formFeedback(
        cause,
        activeFields,
        cause instanceof ApiError && cause.code === 'AUTH_INVALID_PASSWORD_LENGTH'
          ? 'password'
          : undefined,
      )
      fieldErrors.value = feedback.fieldErrors
      error.value = feedback.message
    }
  },
})
const draft = form.useStore((state) => state.values)

function updateField(field: UserField, value: string) {
  form.setFieldValue(field, value)
  delete fieldErrors.value[field]
}

watch(writeAllowed, (allowed) => {
  if (allowed || !mode.value) return
  permissionLost.value = true
  form.setFieldValue('password', '')
})
watch(canGrant, (allowed) => {
  if (!allowed && roleChange.value) rolePermissionLost.value = true
})
const pending = form.useStore((state) => state.isSubmitting)
const title = computed(() => t('system.account.' + (mode.value ?? 'edit')))

function select(id: string) {
  targetId.value = id
  roleId.value = ''
  roleFeedback.value = ''
}
function close() {
  mode.value = undefined
  form.reset(defaults)
}
function open(action: NonNullable<typeof mode.value>, user?: User) {
  error.value = ''
  fieldErrors.value = {}
  blocked.value = false
  permissionLost.value = false
  form.reset(
    user
      ? {
          username: user.username,
          displayName: user.displayName,
          employeeNumber: user.employeeNumber ?? '',
          email: user.email ?? '',
          note: user.note ?? '',
          password: '',
        }
      : defaults,
  )
  version.value = user?.version ?? ''
  mode.value = action
}
async function refresh() {
  await Promise.all([
    client.invalidateQueries({ queryKey: ['system-users'] }),
    client.invalidateQueries({ queryKey: ['system-user'] }),
  ])
}
async function readLatest() {
  if (mode.value !== 'edit') {
    close()
    await refresh()
    return
  }
  const refreshed = await detail.refetch()
  if (!refreshed.data) return
  version.value = refreshed.data.version
  error.value = t('ux.write.confirmlatest')
  blocked.value = false
}
async function changeStatus() {
  if (blocked.value || permissionLost.value || !writeAllowed.value) return
  statePending.value = true
  try {
    await apiRequest('put', '/auth/admin/users/{id}/enabled', {
      path: { id: targetId.value },
      data: { enabled: mode.value === 'enable' },
    })
    close()
    await refresh()
  } catch (cause) {
    error.value = requestFeedback(cause, true)
    blocked.value = needsReload(cause)
  } finally {
    statePending.value = false
  }
}
function confirmRole(action: 'grant' | 'revoke', role?: Role) {
  if (role) roleId.value = role.id
  roleFeedback.value = ''
  rolePermissionLost.value = false
  roleChange.value = action
}
async function writeRole() {
  if (!roleChange.value || !roleDetail.data.value || !canGrant.value || rolePermissionLost.value)
    return
  rolePending.value = true
  roleFeedback.value = ''
  try {
    await apiRequest(
      roleChange.value === 'grant' ? 'put' : 'delete',
      '/auth/admin/users/{userId}/roles/{roleId}',
      {
        path: { userId: targetId.value, roleId: roleId.value },
      },
    )
    roleChange.value = undefined
    roleId.value = ''
  } catch (cause) {
    roleFeedback.value = requestFeedback(cause, true)
    if (needsReload(cause)) roleChange.value = undefined
  } finally {
    rolePending.value = false
    await Promise.all([assigned.refetch(), effective.refetch()])
  }
}
</script>

<template>
  <section class="grid gap-4" aria-labelledby="system-users-title">
    <EverHavenManagementHeader title-id="system-users-title" :title="t('navigation.users')">
      <template #actions>
        <EverHavenButton v-if="auth.can('auth:user:manage')" @click="open('create')">{{
          t('system.account.create')
        }}</EverHavenButton>
      </template>
    </EverHavenManagementHeader>
    <EverHavenListSurface :loading="users.isFetching.value" :loading-text="t('common.loading')">
      <template #toolbar>
        <EverHavenListFilters
          :changed="!!(search.trim() || status)"
          @reset="reset({ status: undefined })"
        >
          <EverHavenCrudSearch v-model="search" :label="t('system.account.searchusers')" />
          <EverHavenSelect
            :model-value="status"
            :options="statusOptions"
            :aria-label="t('common.status')"
            @update:model-value="apply({ status: $event || undefined })"
          />
        </EverHavenListFilters>
      </template>
      <p v-if="users.isError.value" role="alert">{{ requestFeedback(users.error.value) }}</p>
      <VxeTable
        v-else
        class="everhaven-data-table"
        :data="users.data.value?.records ?? []"
        :row-config="{ keyField: 'id', useKey: true }"
      >
        <VxeColumn field="displayName" :title="t('system.account.displayName')" min-width="150">
          <template #default="{ row }"
            ><EverHavenButton variant="ghost" @click="select(row.id)">{{
              row.displayName
            }}</EverHavenButton></template
          >
        </VxeColumn>
        <VxeColumn field="username" :title="t('auth.username')" min-width="180" />
        <VxeColumn
          field="employeeNumber"
          :title="t('system.account.employeeNumber')"
          min-width="120"
        />
        <VxeColumn :title="t('common.status')" min-width="140">
          <template #default="{ row }">{{
            t(
              !row.enabled
                ? 'common.disabled'
                : row.mustChangePassword
                  ? 'system.account.pending'
                  : 'common.enabled',
            )
          }}</template>
        </VxeColumn>
        <VxeColumn :title="t('system.account.roles')" min-width="145">
          <template #default="{ row }">{{ row.roleNames.join(' · ') || '—' }}</template>
        </VxeColumn>
        <VxeColumn :title="t('system.account.lastLogin')" min-width="160">
          <template #default="{ row }">{{
            row.lastSuccessfulLogin
              ? new Intl.DateTimeFormat(locale, { dateStyle: 'medium', timeStyle: 'short' }).format(
                  new Date(row.lastSuccessfulLogin),
                )
              : '—'
          }}</template>
        </VxeColumn>
      </VxeTable>
      <template #footer>
        <EverHavenCrudPagination
          v-model="page"
          :pages="users.data.value?.totalPages ?? 0"
          :summary="t('ux.list.total', [users.data.value?.total ?? 0])"
          :previous-label="t('common.previous')"
          :next-label="t('common.next')"
        />
      </template>
    </EverHavenListSurface>
    <p v-if="detail.isError.value" role="alert">{{ requestFeedback(detail.error.value) }}</p>
    <section
      v-else-if="detail.data.value"
      class="grid gap-4 rounded-lg border bg-card p-5"
      aria-labelledby="selected-user-heading"
    >
      <h2 id="selected-user-heading" class="text-lg font-semibold">
        {{ detail.data.value.displayName }} · {{ detail.data.value.username }}
      </h2>
      <div class="flex flex-wrap gap-2">
        <EverHavenButton
          v-if="auth.can('auth:user:manage')"
          variant="outline"
          @click="open('edit', detail.data.value)"
          >{{ t('system.account.edit') }}</EverHavenButton
        >
        <EverHavenButton
          v-if="auth.can('auth:user:reset-password')"
          variant="outline"
          @click="open('reset', detail.data.value)"
          >{{ t('system.account.reset') }}</EverHavenButton
        >
        <EverHavenButton
          v-if="auth.can('auth:user:set-enabled')"
          variant="outline"
          @click="open(detail.data.value.enabled ? 'disable' : 'enable', detail.data.value)"
        >
          {{ t(detail.data.value.enabled ? 'system.account.disable' : 'system.account.enable') }}
        </EverHavenButton>
        <RouterLink
          v-if="auth.can('auth:session:read')"
          :to="{ name: 'sessions', query: { user: targetId } }"
          >{{ t('navigation.sessions') }}</RouterLink
        >
      </div>
      <template v-if="roleQueriesEnabled">
        <h3>{{ t('system.account.roles') }}</h3>
        <ul class="grid gap-2">
          <li v-for="role in assigned.data.value" :key="role.id" class="flex items-center gap-2">
            {{ role.name }} <small v-if="!role.enabled">{{ t('common.disabled') }}</small>
            <EverHavenButton
              v-if="
                auth.can('auth:role:grant') &&
                (role.apiManaged ||
                  (role.code === 'SYSTEM_ADMIN' && auth.context?.roles.includes('SYSTEM_ADMIN')))
              "
              variant="outline"
              @click="confirmRole('revoke', role)"
              >{{ t('system.role.revoke') }}</EverHavenButton
            >
          </li>
        </ul>
        <div v-if="auth.can('auth:role:grant') && grantOptions.length" class="flex flex-wrap gap-2">
          <EverHavenSelect
            v-model="roleId"
            :options="grantOptions"
            :placeholder="t('system.account.roles')"
          />
          <EverHavenButton :disabled="!roleId" variant="outline" @click="confirmRole('grant')">{{
            t('system.role.grant')
          }}</EverHavenButton>
        </div>
        <p v-if="roleFeedback && !roleChange" role="alert">{{ roleFeedback }}</p>
        <p
          v-if="roles.isError.value || assigned.isError.value || effective.isError.value"
          role="alert"
          class="text-destructive"
        >
          {{ requestFeedback(roles.error.value ?? assigned.error.value ?? effective.error.value) }}
        </p>
        <h3>{{ t('system.account.permissions') }}</h3>
        <p>{{ effective.data.value?.join(' · ') || '—' }}</p>
      </template>
    </section>
    <EverHavenModal
      :open="!!mode"
      :title="title"
      :description="detail.data.value?.username ?? ''"
      :close-label="t('common.cancel')"
      :busy="pending || statePending"
      @close="close"
    >
      <form
        class="grid gap-4"
        @submit.prevent="
          submitWithFocus(
            $event,
            mode === 'enable' || mode === 'disable' ? changeStatus : form.handleSubmit,
          )
        "
      >
        <p v-if="mode === 'disable'">{{ t('system.account.disableImpact') }}</p>
        <p v-if="mode === 'reset'">{{ t('system.account.resetImpact') }}</p>
        <EverHavenFormField
          v-if="mode === 'create'"
          id="new-user-username"
          required
          :label="t('auth.username')"
          :error="permissionLost ? undefined : fieldErrors.username"
          v-slot="{ id, invalid, describedBy }"
        >
          <EverHavenInput
            :id="id"
            aria-required="true"
            :aria-invalid="invalid"
            :aria-describedby="describedBy"
            :model-value="draft.username"
            @update:model-value="updateField('username', $event)"
          />
        </EverHavenFormField>
        <template v-if="mode === 'edit' || mode === 'create'">
          <EverHavenFormField
            v-for="field in fields"
            :id="'user-' + field"
            :key="field"
            :label="t('system.account.' + field)"
            :required="field === 'displayName'"
            :error="permissionLost ? undefined : fieldErrors[field]"
            v-slot="{ id, invalid, describedBy }"
          >
            <EverHavenInput
              :id="id"
              :aria-required="field === 'displayName' || undefined"
              :aria-invalid="invalid"
              :aria-describedby="describedBy"
              :model-value="draft[field]"
              @update:model-value="updateField(field, $event)"
            />
          </EverHavenFormField>
        </template>
        <EverHavenFormField
          v-if="mode === 'create' || mode === 'reset'"
          id="new-user-password"
          required
          :label="t('auth.temporaryPassword')"
          :error="permissionLost ? undefined : fieldErrors.password"
          v-slot="{ id, invalid, describedBy }"
        >
          <EverHavenInput
            :id="id"
            type="password"
            autocomplete="new-password"
            :model-value="draft.password"
            aria-required="true"
            :aria-invalid="invalid"
            :aria-describedby="describedBy"
            @update:model-value="updateField('password', $event)"
          />
        </EverHavenFormField>
        <p v-if="permissionLost" class="text-sm text-destructive" role="alert" tabindex="-1">
          {{ t('system.write.permissionlost') }}
        </p>
        <p v-else-if="error" class="text-sm text-destructive" role="alert" tabindex="-1">
          {{ error }}
        </p>
        <div class="flex gap-2">
          <EverHavenButton
            v-if="blocked && !permissionLost"
            variant="outline"
            @click="readLatest"
            >{{ t('ux.write.readLatest') }}</EverHavenButton
          >
          <EverHavenButton
            type="submit"
            :disabled="pending || statePending || blocked || permissionLost || !writeAllowed"
          >
            {{ title }}
          </EverHavenButton>
        </div>
      </form>
      <template v-if="permissionLost" #footer>
        <EverHavenButton variant="outline" @click="close">{{ t('common.close') }}</EverHavenButton>
      </template>
    </EverHavenModal>
    <EverHavenModal
      :open="!!roleChange"
      :title="t(roleChange === 'grant' ? 'system.role.grant' : 'system.role.revoke')"
      :description="selectedRole?.name ?? ''"
      :close-label="t('common.cancel')"
      :busy="rolePending"
      @close="roleChange = undefined"
    >
      <div class="grid gap-3">
        <p v-if="roleChange === 'grant'">{{ t('system.role.impact') }}</p>
        <p v-if="roleDetail.isError.value" role="alert" class="text-destructive">
          {{ requestFeedback(roleDetail.error.value) }}
        </p>
        <p v-else>{{ roleDetail.data.value?.permissionCodes.join(' · ') }}</p>
        <p v-if="rolePermissionLost" role="alert">{{ t('system.write.permissionlost') }}</p>
        <p v-else-if="roleFeedback" role="alert">{{ roleFeedback }}</p>
        <EverHavenButton
          :disabled="rolePending || !roleDetail.data.value || !canGrant || rolePermissionLost"
          @click="writeRole"
        >
          {{ t(roleChange === 'grant' ? 'system.role.grant' : 'system.role.revoke') }}
        </EverHavenButton>
      </div>
    </EverHavenModal>
  </section>
</template>
