<script setup lang="ts">
import { useQuery } from '@tanstack/vue-query'
import { computed } from 'vue'
import { apiRequest, requestFeedback, type Payload } from '@/shared/api'
import { useLocale } from '@/shared/i18n'
import { EverHavenButton, EverHavenInput } from '@/shared/ui'
import { VxeColumn, VxeTable } from '@/shared/ui/data-table'
import {
  EverHavenCrudPagination,
  EverHavenCrudSearch,
  EverHavenListFilters,
  EverHavenListSurface,
  EverHavenManagementHeader,
  useListQuery,
} from '@/shared/ui/management'

const { t, locale } = useLocale()
const { search, keyword, page, filterValue, apply, reset } = useListQuery()
const type = computed(() => (filterValue('view') === 'login' ? 'login' : 'management'))
const fromDate = computed(() => filterValue('from'))
const throughDate = computed(() => filterValue('through'))
const dateCount = computed(() => Number(!!fromDate.value) + Number(!!throughDate.value))
const changed = computed(() => !!search.value.trim() || dateCount.value > 0)
const rangeError = computed(() =>
  fromDate.value && throughDate.value && fromDate.value > throughDate.value
    ? t('ux.list.daterange')
    : '',
)
const actorError = computed(() =>
  type.value === 'management' &&
  keyword.value &&
  (!/^[1-9][0-9]{0,18}$/.test(keyword.value) || BigInt(keyword.value) > 9223372036854775807n)
    ? t('common.invalidInput')
    : '',
)

function dateBoundary(value: string, exclusive = false) {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) return undefined
  const date = new Date(value + 'T00:00:00')
  if (Number.isNaN(date.getTime())) return undefined
  if (exclusive) date.setDate(date.getDate() + 1)
  return date.toISOString()
}

type AuditPage =
  | Payload<'post', '/auth/admin/login-history/page'>
  | Payload<'post', '/auth/admin/management-history/page'>
const query = useQuery({
  queryKey: computed(
    () =>
      [
        'security-audit',
        type.value,
        keyword.value,
        fromDate.value,
        throughDate.value,
        page.value,
      ] as const,
  ),
  enabled: computed(() => !rangeError.value && !actorError.value),
  queryFn: ({ signal, queryKey }): Promise<AuditPage> => {
    const [, view, keyword, from, through, pageNo] = queryKey
    const data = { pageNo, pageSize: 20 }
    const range = { from: dateBoundary(from), to: dateBoundary(through, true) }
    return view === 'login'
      ? apiRequest('post', '/auth/admin/login-history/page', {
          signal,
          data: { ...data, params: { ...range, username: keyword || undefined } },
        })
      : apiRequest('post', '/auth/admin/management-history/page', {
          signal,
          data: { ...data, params: { ...range, actorId: keyword || undefined } },
        })
  },
})
function show(next: typeof type.value) {
  if (next !== type.value)
    reset({ view: next === 'login' ? 'login' : undefined, from: undefined, through: undefined })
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
        <EverHavenListFilters
          :changed="changed"
          :additional-count="dateCount"
          @reset="reset({ from: undefined, through: undefined })"
        >
          <EverHavenCrudSearch
            v-model="search"
            :label="t(type === 'login' ? 'auth.username' : 'system.audit.actorid')"
            :inputmode="type === 'management' ? 'numeric' : undefined"
            :maxlength="type === 'management' ? 19 : 64"
          />
          <template #more>
            <label class="grid gap-1">
              <span>{{ t('ux.list.fromdate') }}</span>
              <EverHavenInput
                type="date"
                :model-value="fromDate"
                :max="throughDate || undefined"
                @update:model-value="apply({ from: $event || undefined })"
              />
            </label>
            <label class="grid gap-1">
              <span>{{ t('ux.list.throughdate') }}</span>
              <EverHavenInput
                type="date"
                :model-value="throughDate"
                :min="fromDate || undefined"
                @update:model-value="apply({ through: $event || undefined })"
              />
            </label>
          </template>
        </EverHavenListFilters>
      </template>
      <p v-if="rangeError || actorError" role="alert">{{ rangeError || actorError }}</p>
      <p v-else-if="query.isError.value" role="alert">{{ requestFeedback(query.error.value) }}</p>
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
