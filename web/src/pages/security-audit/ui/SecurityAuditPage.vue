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
function describe(details: Record<string, unknown> | undefined) {
  if (!details) return '—'
  if (typeof details.reason === 'string') return details.reason
  if (typeof details.locale === 'string') return details.locale
  if (typeof details.roleId === 'string') return t('navigation.roles') + ' · ' + details.roleId
  if (
    typeof details.after === 'object' &&
    details.after &&
    'displayName' in details.after &&
    typeof details.after.displayName === 'string'
  )
    return details.after.displayName
  return '—'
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
            :aria-label="t(type === 'login' ? 'auth.username' : 'system.audit.actor')"
            :placeholder="t(type === 'login' ? 'auth.username' : 'system.audit.actor')"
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
        <VxeColumn field="eventType" :title="t('system.audit.event')" min-width="180" />
        <VxeColumn field="outcome" :title="t('system.audit.result')" min-width="100" />
        <VxeColumn
          :field="type === 'management' ? 'actorSubject' : 'username'"
          :title="t('system.audit.actor')"
          min-width="160"
        />
        <VxeColumn
          v-if="type === 'management'"
          field="targetId"
          :title="t('system.audit.target')"
          min-width="160"
        />
        <VxeColumn v-if="type === 'management'" :title="t('system.audit.detail')" min-width="160">
          <template #default="{ row }">{{ describe(row.details) }}</template>
        </VxeColumn>
        <VxeColumn field="requestId" :title="t('system.audit.request')" min-width="180" />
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
