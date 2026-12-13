<script setup lang="ts">
import { useQuery } from '@tanstack/vue-query'
import { computed, ref } from 'vue'
import { apiRequest, requestFeedback, type Payload } from '@/shared/api'
import { useLocale } from '@/shared/i18n'
import { EverHavenButton, EverHavenInput } from '@/shared/ui'
import { VxeColumn, VxeTable } from '@/shared/ui/data-table'
import {
  EverHavenCrudPagination,
  EverHavenListSurface,
  EverHavenManagementHeader,
} from '@/shared/ui/management'

const { t, locale } = useLocale()
const type = ref<'management' | 'login'>('management')
const page = ref(1)
const search = ref('')
const filter = ref('')
type AuditPage =
  | Payload<'post', '/auth/admin/login-history/page'>
  | Payload<'post', '/auth/admin/management-history/page'>
const query = useQuery<AuditPage>({
  queryKey: computed(() => ['security-audit', type.value, filter.value, page.value]),
  queryFn: ({ signal }) => {
    const data = { pageNo: page.value, pageSize: 20 }
    return type.value === 'login'
      ? apiRequest('post', '/auth/admin/login-history/page', {
          signal,
          data: { ...data, params: { username: filter.value || undefined } },
        })
      : apiRequest('post', '/auth/admin/management-history/page', {
          signal,
          data: { ...data, params: { actorId: filter.value || undefined } },
        })
  },
})
function show(next: typeof type.value) {
  type.value = next
  search.value = ''
  filter.value = ''
  page.value = 1
}
function findEvents() {
  filter.value = search.value.trim()
  page.value = 1
}
type ManagementEntry = Payload<'post', '/auth/admin/management-history/page'>['records'][number]

function auditLabel(group: 'events' | 'outcomes' | 'targets', value?: string | null) {
  if (!value) return t('common.unknown')
  const key = `system.audit.${group}.${value.toLowerCase()}`
  const label = t(key)
  return label === key ? t('common.unknown') : label
}

function actor(row: ManagementEntry) {
  if (row.actorUsername) return row.actorUsername
  if (row.actorSubject === 'ADMIN_PROVISION') return t('system.audit.provisioning')
  return t('common.unknown')
}

function target(row: ManagementEntry) {
  const details = row.details
  const snapshot = details?.after
  const name =
    row.targetLabel ??
    (row.targetType === 'LOCALE' ? details?.locale : undefined) ??
    (snapshot && typeof snapshot === 'object' && 'name' in snapshot ? snapshot.name : undefined)
  if (row.eventType === 'ADMIN_ACCESS_DENIED' && typeof details?.route === 'string') {
    const route = details.route
    if (route.startsWith('/auth/admin/users/') && route.includes('/sessions'))
      return t('navigation.sessions')
    if (route.startsWith('/auth/admin/users/') && route.includes('/roles'))
      return t('navigation.roles')
    if (route.startsWith('/auth/admin/users')) return t('navigation.users')
    if (route.startsWith('/auth/admin/roles')) return t('navigation.roles')
    if (route.startsWith('/i18n/messages')) return t('navigation.messages')
    if (route.startsWith('/i18n/locales')) return t('navigation.languages')
  }
  return [auditLabel('targets', row.targetType), name].filter(Boolean).join(' · ')
}

function describe(row: ManagementEntry) {
  const values = row.details
  const result: string[] = []
  if (!values) return result
  if (row.roleLabel) result.push(`${t('system.audit.targets.role')} · ${row.roleLabel}`)
  if (typeof values.reason === 'string')
    result.push(`${t('system.session.reason')} · ${values.reason}`)
  if (typeof values.revokedCount === 'number')
    result.push(t('system.session.revoked', [values.revokedCount]))
  if (typeof values.locale === 'string' && row.targetType !== 'LOCALE') {
    result.push(`${t('navigation.languages')} · ${values.locale}`)
  }
  if (typeof values.enabled === 'boolean')
    result.push(t(values.enabled ? 'common.enabled' : 'common.disabled'))
  if (Array.isArray(values.permissionsAdded) && Array.isArray(values.permissionsRemoved)) {
    result.push(
      t('system.audit.permissionchanges', [
        values.permissionsAdded.length,
        values.permissionsRemoved.length,
      ]),
    )
  }
  return result
}
function time(value: string) {
  return new Intl.DateTimeFormat(locale.value, { dateStyle: 'medium', timeStyle: 'short' }).format(
    new Date(value),
  )
}
</script>

<template>
  <section class="grid gap-4" aria-labelledby="security-audit-title">
    <EverHavenManagementHeader title-id="security-audit-title" :title="t('navigation.audit')" />
    <EverHavenListSurface :loading="query.isFetching.value" :loading-text="t('common.loading')">
      <template #toolbar>
        <div class="flex gap-2">
          <EverHavenButton
            :variant="type === 'management' ? 'default' : 'outline'"
            @click="show('management')"
            >{{ t('system.audit.management') }}</EverHavenButton
          >
          <EverHavenButton
            :variant="type === 'login' ? 'default' : 'outline'"
            @click="show('login')"
            >{{ t('system.audit.login') }}</EverHavenButton
          >
        </div>
        <form class="flex gap-2" @submit.prevent="findEvents">
          <EverHavenInput
            v-model="search"
            :type="type === 'login' ? 'search' : 'text'"
            :inputmode="type === 'management' ? 'numeric' : undefined"
            :aria-label="t(type === 'login' ? 'auth.username' : 'system.audit.actorid')"
            :placeholder="t(type === 'login' ? 'auth.username' : 'system.audit.actorid')"
            :pattern="type === 'management' ? '[1-9][0-9]*' : undefined"
          />
          <EverHavenButton type="submit" variant="outline">{{
            t('common.search')
          }}</EverHavenButton>
        </form>
      </template>
      <p v-if="query.isError.value" role="alert">{{ requestFeedback(query.error.value) }}</p>
      <VxeTable v-else class="everhaven-data-table" :data="query.data.value?.records ?? []">
        <VxeColumn :title="t('system.audit.time')" min-width="160">
          <template #default="{ row }">{{ time(row.occurredAt) }}</template>
        </VxeColumn>
        <VxeColumn :title="t('system.audit.event')" min-width="165">
          <template #default="{ row }">{{ auditLabel('events', row.eventType) }}</template>
        </VxeColumn>
        <VxeColumn :title="t('system.audit.result')" min-width="92">
          <template #default="{ row }">{{ auditLabel('outcomes', row.outcome) }}</template>
        </VxeColumn>
        <VxeColumn :title="t('system.audit.actor')" min-width="120">
          <template #default="{ row }">
            {{ type === 'management' ? actor(row) : (row.username ?? t('common.unknown')) }}
          </template>
        </VxeColumn>
        <VxeColumn v-if="type === 'management'" :title="t('system.audit.target')" min-width="140">
          <template #default="{ row }">{{ target(row) }}</template>
        </VxeColumn>
        <VxeColumn v-if="type === 'management'" :title="t('system.audit.detail')" min-width="220">
          <template #default="{ row }">
            <div v-for="(line, index) in describe(row)" :key="index" class="whitespace-normal">
              {{ line }}
            </div>
          </template>
        </VxeColumn>
        <VxeColumn :title="t('system.audit.diagnostics')" min-width="180">
          <template #default="{ row }">
            <details class="whitespace-normal break-all">
              <summary class="cursor-pointer">{{ t('system.audit.diagnostics') }}</summary>
              <div>{{ t('system.audit.event') }} · {{ row.eventType }} / {{ row.outcome }}</div>
              <div v-if="row.id">{{ t('system.audit.recordid') }} · {{ row.id }}</div>
              <div v-if="row.actorSubject">
                {{ t('system.audit.actorid') }} · {{ row.actorSubject }}
              </div>
              <div v-if="row.targetId">
                {{ t('system.audit.target') }} · {{ row.targetType }} / {{ row.targetId }}
              </div>
              <div v-if="row.sessionId">
                {{ t('system.session.reference') }} · {{ row.sessionId }}
              </div>
              <div v-if="row.requestId">{{ t('system.audit.request') }} · {{ row.requestId }}</div>
              <div v-if="row.details?.roleId">
                {{ t('system.audit.targets.role') }} · {{ row.details.roleId }}
              </div>
              <div v-if="row.details?.messageKey">
                {{ t('system.messages.key') }} · {{ row.details.messageKey }}
              </div>
              <div v-if="row.details?.route">{{ row.details.method }} {{ row.details.route }}</div>
            </details>
          </template>
        </VxeColumn>
      </VxeTable>
      <template #footer>
        <EverHavenCrudPagination
          v-model="page"
          :pages="query.data.value?.totalPages ?? 0"
          :summary="t('ux.list.total', [query.data.value?.total ?? 0])"
          :previous-label="t('common.previous')"
          :next-label="t('common.next')"
        />
      </template>
    </EverHavenListSurface>
  </section>
</template>
