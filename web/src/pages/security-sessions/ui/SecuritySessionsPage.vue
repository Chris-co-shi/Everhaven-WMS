<script setup lang="ts">
import { useForm } from '@tanstack/vue-form'
import { useQuery } from '@tanstack/vue-query'
import { computed, ref, watch } from 'vue'
import { ApiError, apiRequest, requestFeedback, type Payload } from '@/shared/api'
import { useAuthSessionStore } from '@/shared/auth'
import { useLocale } from '@/shared/i18n'
import { EverHavenButton, EverHavenFormField, EverHavenInput, EverHavenSelect } from '@/shared/ui'
import { VxeColumn, VxeTable } from '@/shared/ui/data-table'
import {
  EverHavenCrudPagination,
  EverHavenListFilters,
  EverHavenListSurface,
  EverHavenManagementHeader,
  EverHavenModal,
  useListQuery,
} from '@/shared/ui/management'

const { t, locale } = useLocale()
const auth = useAuthSessionStore()
const { page, filterValue, apply } = useListQuery()
const draftSearch = ref('')
const search = ref('')
const userId = computed(() => filterValue('user'))
const status = computed(() => {
  const value = filterValue('status')
  return value === 'ACTIVE' || value === 'ENDED' || value === 'EXPIRED' ? value : undefined
})
const statusOptions = computed(() => [
  { value: '', label: t('ux.list.allstatuses') },
  { value: 'ACTIVE', label: t('system.session.active') },
  { value: 'ENDED', label: t('system.session.ended') },
  { value: 'EXPIRED', label: t('system.session.expired') },
])
type Session = Payload<'post', '/auth/admin/users/{userId}/sessions/page'>['records'][number]
const revoke = ref<{ session?: Session; commandId?: string; userId: string; account: string }>()
const permissionLost = ref(false)
const writeAllowed = computed(
  () =>
    !!revoke.value &&
    auth.can(revoke.value.session ? 'auth:session:revoke' : 'auth:session:revoke-all'),
)
watch(writeAllowed, (allowed) => {
  if (!allowed && revoke.value) permissionLost.value = true
})
const pendingCommand = ref<{ commandId: string; userId: string }>()
const feedback = ref('')
const error = ref('')
const users = useQuery({
  queryKey: computed(() => ['session-user-search', search.value]),
  enabled: computed(() => auth.can('auth:user:read')),
  queryFn: ({ signal }) =>
    apiRequest('post', '/auth/admin/users/page', {
      signal,
      data: { pageNo: 1, pageSize: 20, params: { keyword: search.value } },
    }),
})
const matching = computed(
  () =>
    users.data.value?.records.map((user) => ({
      value: user.id,
      label: user.displayName + ' · ' + user.username,
    })) ?? [],
)
const sessionList = useQuery({
  queryKey: computed(() => ['security-sessions', userId.value, status.value, page.value]),
  enabled: computed(() => !!userId.value),
  queryFn: ({ signal }) =>
    apiRequest('post', '/auth/admin/users/{userId}/sessions/page', {
      signal,
      path: { userId: userId.value },
      data: { pageNo: page.value, pageSize: 20, params: { status: status.value } },
    }),
})
const form = useForm({
  defaultValues: { reason: '' },
  onSubmit: async ({ value }) => {
    const command = revoke.value
    if (!command || pendingCommand.value || permissionLost.value || !writeAllowed.value) return
    error.value = ''
    try {
      const result = command.session
        ? await apiRequest('post', '/auth/admin/users/{userId}/sessions/{sessionId}/revoke', {
            path: { userId: command.userId, sessionId: command.session.id },
            data: value,
          })
        : await apiRequest('post', '/auth/admin/users/{userId}/sessions/revoke-all', {
            path: { userId: command.userId },
            data: { commandId: command.commandId ?? '', reason: value.reason },
          })
      feedback.value = t('system.session.revoked', [result.revokedCount])
      revoke.value = undefined
      await sessionList.refetch()
    } catch (cause) {
      error.value = requestFeedback(cause, true)
      if (cause instanceof ApiError && cause.writeOutcomeUnknown) {
        if (command.commandId)
          pendingCommand.value = { userId: command.userId, commandId: command.commandId }
        revoke.value = undefined
        await sessionList.refetch()
      }
    }
  },
})
const draft = form.useStore((state) => state.values)
const busy = form.useStore((state) => state.isSubmitting)
function open(session?: Session) {
  form.reset()
  permissionLost.value = false
  error.value = ''
  feedback.value = ''
  const target = {
    userId: userId.value,
    account: matching.value.find((entry) => entry.value === userId.value)?.label ?? userId.value,
  }
  revoke.value = session ? { ...target, session } : { ...target, commandId: crypto.randomUUID() }
}

function loginClient(agent?: string | null) {
  if (!agent) return t('common.unknown')
  const browsers: [RegExp, string][] = [
    [/Edg(?:A|iOS)?\//, 'Edge'],
    [/OPR\//, 'Opera'],
    [/Firefox\/|FxiOS\//, 'Firefox'],
    [/Chrome\/|CriOS\//, 'Chrome'],
    [/Safari\//, 'Safari'],
  ]
  const platforms: [RegExp, string][] = [
    [/Android/, 'Android'],
    [/iPad|iPhone|iPod/, 'iOS'],
    [/Windows/, 'Windows'],
    [/Mac OS X/, 'macOS'],
    [/Linux/, 'Linux'],
  ]
  const name = browsers.find(([pattern]) => pattern.test(agent))?.[1]
  const os = platforms.find(([pattern]) => pattern.test(agent))?.[1]
  return [name ?? t('common.unknown'), os].filter(Boolean).join(' · ')
}
function time(timestamp: string | null) {
  return timestamp
    ? new Intl.DateTimeFormat(locale.value, { dateStyle: 'medium', timeStyle: 'medium' }).format(
        new Date(timestamp),
      )
    : '—'
}
async function checkResult() {
  if (!pendingCommand.value) return
  error.value = ''
  try {
    const result = await apiRequest(
      'get',
      '/auth/admin/users/{userId}/sessions/revocations/{commandId}',
      {
        path: pendingCommand.value,
      },
    )
    feedback.value = t('system.session.revoked', [result.revokedCount])
    pendingCommand.value = undefined
    await sessionList.refetch()
  } catch (cause) {
    error.value = requestFeedback(cause)
  }
}
</script>

<template>
  <section class="grid gap-4" aria-labelledby="security-sessions-title">
    <EverHavenManagementHeader title-id="security-sessions-title" :title="t('navigation.sessions')">
      <template #actions>
        <EverHavenButton
          v-if="userId && auth.can('auth:session:revoke-all')"
          :disabled="!!pendingCommand"
          @click="open()"
        >
          {{ t('system.session.revokeAll') }}
        </EverHavenButton>
      </template>
    </EverHavenManagementHeader>
    <div v-if="auth.can('auth:user:read')" class="flex flex-wrap gap-2">
      <form class="flex gap-2" @submit.prevent="search = draftSearch.trim()">
        <EverHavenInput
          v-model="draftSearch"
          type="search"
          :aria-label="t('common.search')"
          :placeholder="t('common.search')"
        />
        <EverHavenButton type="submit" variant="outline">{{ t('common.search') }}</EverHavenButton>
      </form>
      <EverHavenSelect
        :model-value="userId"
        :options="matching"
        :placeholder="t('navigation.users')"
        @update:model-value="apply({ user: $event, status: undefined })"
      />
    </div>
    <p v-if="users.isError.value" role="alert">{{ requestFeedback(users.error.value) }}</p>
    <p v-if="feedback" role="status">{{ feedback }}</p>
    <p v-if="error && !revoke" role="alert">{{ error }}</p>
    <EverHavenButton v-if="pendingCommand" variant="outline" @click="checkResult">{{
      t('system.session.lookup')
    }}</EverHavenButton>
    <EverHavenListSurface
      v-if="userId"
      :loading="sessionList.isFetching.value"
      :loading-text="t('common.loading')"
    >
      <template #toolbar>
        <EverHavenListFilters :changed="!!status" @reset="apply({ status: undefined })">
          <EverHavenSelect
            :model-value="status ?? ''"
            :options="statusOptions"
            :aria-label="t('common.status')"
            @update:model-value="apply({ status: $event || undefined })"
          />
        </EverHavenListFilters>
      </template>
      <p v-if="sessionList.isError.value" role="alert">
        {{ requestFeedback(sessionList.error.value) }}
      </p>
      <VxeTable v-else class="everhaven-data-table" :data="sessionList.data.value?.records ?? []">
        <VxeColumn :title="t('system.session.identity')" min-width="235">
          <template #default="{ row }">
            <div :title="row.loginUserAgent">{{ loginClient(row.loginUserAgent) }}</div>
            <div class="text-muted-foreground">{{ row.loginIp ?? t('common.unknown') }}</div>
            <div class="text-muted-foreground">
              {{ t('system.session.reference') }} {{ row.id }}
            </div>
          </template>
        </VxeColumn>
        <VxeColumn :title="t('system.session.createdAt')" min-width="155">
          <template #default="{ row }">{{ time(row.createdAt) }}</template>
        </VxeColumn>
        <VxeColumn :title="t('system.session.expiresAt')" min-width="155">
          <template #default="{ row }">{{ time(row.expiresAt) }}</template>
        </VxeColumn>
        <VxeColumn :title="t('common.status')" min-width="100">
          <template #default="{ row }">{{
            t('system.session.' + row.status.toLowerCase())
          }}</template>
        </VxeColumn>
        <VxeColumn
          v-if="auth.can('auth:session:revoke')"
          :title="t('system.session.revoke')"
          min-width="130"
        >
          <template #default="{ row }">
            <EverHavenButton v-if="row.status === 'ACTIVE'" variant="outline" @click="open(row)">{{
              t('system.session.revoke')
            }}</EverHavenButton>
          </template>
        </VxeColumn>
      </VxeTable>
      <template #footer>
        <EverHavenCrudPagination
          v-model="page"
          :pages="sessionList.data.value?.totalPages ?? 0"
          :summary="t('ux.list.total', [sessionList.data.value?.total ?? 0])"
          :previous-label="t('common.previous')"
          :next-label="t('common.next')"
        />
      </template>
    </EverHavenListSurface>
    <EverHavenModal
      :open="!!revoke"
      :title="t(revoke?.session ? 'system.session.revoke' : 'system.session.revokeAll')"
      :description="revoke?.account ?? ''"
      :close-label="t('common.cancel')"
      :busy="busy"
      @close="revoke = undefined"
    >
      <form class="grid gap-4" @submit.prevent="form.handleSubmit">
        <p>{{ t(revoke?.session ? 'system.session.singleimpact' : 'system.session.allimpact') }}</p>
        <dl v-if="revoke?.session" class="grid gap-1">
          <dt>{{ t('system.session.identity') }}</dt>
          <dd>
            {{ loginClient(revoke.session.loginUserAgent) }} ·
            {{ revoke.session.loginIp ?? t('common.unknown') }}
          </dd>
          <dd>{{ t('system.session.reference') }} {{ revoke.session.id }}</dd>
          <dd>{{ t('system.session.createdAt') }} {{ time(revoke.session.createdAt) }}</dd>
        </dl>
        <EverHavenFormField id="session-reason" required :label="t('system.session.reason')">
          <EverHavenInput
            id="session-reason"
            :model-value="draft.reason"
            :maxlength="256"
            @update:model-value="form.setFieldValue('reason', $event)"
          />
        </EverHavenFormField>
        <p v-if="permissionLost" role="alert">{{ t('system.write.permissionlost') }}</p>
        <p v-else-if="error" role="alert">{{ error }}</p>
        <EverHavenButton
          type="submit"
          :disabled="busy || permissionLost || !writeAllowed || !draft.reason.trim()"
        >
          {{ t(revoke?.session ? 'system.session.revoke' : 'system.session.revokeAll') }}
        </EverHavenButton>
      </form>
    </EverHavenModal>
  </section>
</template>
