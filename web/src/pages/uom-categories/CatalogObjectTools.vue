<script setup lang="ts">
import { computed, onScopeDispose, ref } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { useForm } from '@tanstack/vue-form'
import { ApiError, requestFeedback } from '@/shared/api'
import { useAuthSessionStore } from '@/shared/auth'
import { useLocale } from '@/shared/i18n'
import { EverHavenButton, EverHavenFormField, EverHavenInput, submitWithFocus } from '@/shared/ui'
import { EverHavenModal } from '@/shared/ui/management'
import {
  catalogOperations,
  units,
  type Category,
  type LifecycleAction,
  type ObjectKind,
  type Unit,
} from './api'

const props = defineProps<{ kind: ObjectKind; record: Category | Unit }>()
const emit = defineEmits<{ changed: [] }>()
const session = useAuthSessionStore()
const { t } = useLocale()
const mode = ref<LifecycleAction | 'history'>()
const page = ref(1)
const problem = ref('')
const uncertain = ref<string>()
const pending = ref(false)
const scope = new AbortController()
onScopeDispose(() => scope.abort())
const prefix = computed(
  () => `masterdata:${props.kind === 'category' ? 'uom-categories' : 'units'}:`,
)
const actions = computed(() => {
  if (props.record.status === 'VOID') return []
  const allowed: LifecycleAction[] = [
    props.record.status === 'ENABLED' ? 'disable' : 'enable',
    'void',
    'delete',
  ]
  return allowed.filter((action) => session.can(prefix.value + action))
})

const details = useQuery({
  queryKey: computed(
    () =>
      [
        'uom-dependency',
        session.generation,
        session.authorizationRevision,
        props.kind,
        props.record.id,
        props.record.revision,
        mode.value,
      ] as const,
  ),
  enabled: computed(() => mode.value !== undefined && mode.value !== 'history'),
  staleTime: 0,
  queryFn: ({ queryKey: [, , , kind, id, , action], signal }) => {
    if (!action || action === 'history') return null
    return catalogOperations.dependencies(kind, id, action, signal)
  },
})
const history = useQuery({
  queryKey: computed(
    () =>
      [
        'uom-history',
        session.generation,
        session.authorizationRevision,
        props.kind,
        props.record.id,
        page.value,
      ] as const,
  ),
  enabled: computed(() => mode.value === 'history' && session.can(prefix.value + 'history')),
  queryFn: ({ queryKey: [, , , kind, id, pageNo], signal }) =>
    catalogOperations.history(kind, id, pageNo, signal),
})

const canPreviewUnits = computed(
  () =>
    props.kind === 'category' &&
    mode.value === 'disable' &&
    session.can('masterdata:units:read') &&
    !!details.data.value?.warnings.length,
)
const affectedUnits = useQuery({
  queryKey: computed(
    () =>
      [
        'uom-affected-units',
        session.generation,
        session.authorizationRevision,
        props.record.id,
        props.record.revision,
        page.value,
      ] as const,
  ),
  enabled: canPreviewUnits,
  queryFn: ({ queryKey: [, , , categoryId, , pageNo], signal }) =>
    units.page({ pageNo, pageSize: 10, params: { categoryId, status: 'ENABLED' } }, signal),
})

const form = useForm({
  defaultValues: { reason: '' },
  onSubmit: async ({ value }) => {
    const action = mode.value
    const preflight = details.data.value
    if (
      !action ||
      action === 'history' ||
      !preflight?.allowed ||
      preflight.revision !== props.record.revision ||
      uncertain.value ||
      !value.reason.trim()
    )
      return
    const requestId = crypto.randomUUID()
    problem.value = ''
    try {
      await catalogOperations.act(props.kind, props.record.id, action, {
        revision: preflight.revision,
        reason: value.reason,
        requestId,
      })
      if (!scope.signal.aborted) done()
    } catch (error) {
      if (scope.signal.aborted) return
      if (error instanceof ApiError && error.writeOutcomeUnknown) uncertain.value = requestId
      problem.value = requestFeedback(error)
    }
  },
})
const busy = form.useStore((state) => state.isSubmitting)
const canRun = computed(
  () =>
    details.data.value?.allowed &&
    details.data.value.revision === props.record.revision &&
    !details.isFetching.value &&
    !uncertain.value,
)

async function recover() {
  const action = mode.value
  const id = uncertain.value
  if (!id || !action || action === 'history' || pending.value) return
  pending.value = true
  try {
    await catalogOperations.receipt(props.kind, id, action, scope.signal)
    if (!scope.signal.aborted) done()
  } catch (error) {
    if (!scope.signal.aborted) problem.value = requestFeedback(error)
  } finally {
    pending.value = false
  }
}

function done() {
  close()
  emit('changed')
}
function close() {
  mode.value = undefined
  form.reset()
  problem.value = ''
  uncertain.value = undefined
  page.value = 1
}

function blockedText(code: string) {
  return t(
    code === 'MD_USAGE_LOCKED'
      ? 'masterdata.uom.blocked_usage'
      : 'masterdata.uom.blocked_dependency',
  )
}
</script>

<template>
  <div class="flex flex-wrap gap-1">
    <EverHavenButton v-for="action in actions" :key="action" variant="ghost" @click="mode = action">
      {{ t('masterdata.uom.' + action) }}
    </EverHavenButton>
    <EverHavenButton
      v-if="session.can(prefix + 'history')"
      variant="ghost"
      @click="mode = 'history'"
    >
      {{ t('masterdata.uom.history') }}
    </EverHavenButton>
  </div>
  <EverHavenModal
    v-if="mode"
    open
    :title="t('masterdata.uom.' + mode) + ' · ' + record.code"
    :description="mode === 'history' ? record.name : t('masterdata.uom.operation_help')"
    :close-label="t('common.close')"
    :busy="busy || pending"
    :busy-text="t('common.saving')"
    :width="mode === 'history' ? 740 : 460"
    @close="close"
  >
    <div v-if="mode === 'history'" class="grid gap-3">
      <p v-if="history.isFetching.value" role="status">{{ t('system.common.loading') }}</p>
      <p v-if="history.error.value" role="alert">{{ requestFeedback(history.error.value) }}</p>
      <p v-if="history.data.value?.total === 0">{{ t('system.common.noResults') }}</p>
      <details
        v-for="entry in history.data.value?.records"
        :key="entry.eventId"
        class="rounded border p-3"
      >
        <summary>
          {{ entry.occurredAt }} · {{ t('masterdata.uom.' + entry.action.toLowerCase()) }} ·
          {{ entry.result }}
        </summary>
        <dl class="mt-2 grid gap-2 break-all">
          <div>{{ t('masterdata.uom.actor') }} {{ entry.actorId }}</div>
          <div>{{ t('masterdata.uom.event_id') }} {{ entry.eventId }}</div>
          <div>{{ t('masterdata.uom.correlation') }} {{ entry.correlationId }}</div>
          <div v-if="entry.reason">{{ t('masterdata.uom.reason') }} {{ entry.reason }}</div>
          <div v-if="entry.before">
            {{ t('masterdata.uom.before') }}
            <pre class="whitespace-pre-wrap">{{ JSON.stringify(entry.before, null, 2) }}</pre>
          </div>
          <div v-if="entry.after">
            {{ t('masterdata.uom.after') }}
            <pre class="whitespace-pre-wrap">{{ JSON.stringify(entry.after, null, 2) }}</pre>
          </div>
        </dl>
      </details>
      <div v-if="(history.data.value?.totalPages ?? 0) > 1" class="flex items-center gap-3">
        <EverHavenButton variant="outline" :disabled="page === 1" @click="page--"
          >‹</EverHavenButton
        >
        <span>{{ page }} / {{ history.data.value?.totalPages }}</span>
        <EverHavenButton
          variant="outline"
          :disabled="page >= (history.data.value?.totalPages ?? 0)"
          @click="page++"
          >›</EverHavenButton
        >
      </div>
    </div>
    <form
      v-else
      :id="'uom-action-' + record.id"
      class="everhaven-form-section"
      @submit.prevent="(event) => submitWithFocus(event, form.handleSubmit)"
    >
      <p v-if="details.isFetching.value" role="status">{{ t('system.common.loading') }}</p>
      <p v-if="details.error.value" role="alert">{{ requestFeedback(details.error.value) }}</p>
      <p v-for="warning in details.data.value?.warnings" :key="warning" role="status">
        {{ t(warning) }}
      </p>
      <section v-if="canPreviewUnits" class="grid gap-2">
        <p v-if="affectedUnits.isFetching.value" role="status">{{ t('system.common.loading') }}</p>
        <p v-if="affectedUnits.error.value" role="alert">
          {{ requestFeedback(affectedUnits.error.value) }}
        </p>
        <template v-if="affectedUnits.data.value">
          <h3>{{ t('masterdata.uom.affected_units', [affectedUnits.data.value.total]) }}</h3>
          <ul v-if="affectedUnits.data.value.records.length" class="list-inside list-disc">
            <li v-for="unit in affectedUnits.data.value.records" :key="unit.id">
              {{ unit.code }} · {{ unit.name }}
            </li>
          </ul>
          <div v-if="affectedUnits.data.value.totalPages > 1" class="flex gap-2">
            <EverHavenButton variant="outline" :disabled="page === 1" @click="page--">{{
              t('common.previous')
            }}</EverHavenButton>
            <EverHavenButton
              variant="outline"
              :disabled="page >= affectedUnits.data.value.totalPages"
              @click="page++"
              >{{ t('common.next') }}</EverHavenButton
            >
          </div>
        </template>
      </section>
      <p v-for="code in details.data.value?.blockers" :key="code" role="alert">
        {{ blockedText(code) }}
      </p>
      <p v-if="details.data.value && details.data.value.revision !== record.revision" role="alert">
        {{ t('masterdata.uom.latest_revision') }} {{ details.data.value.revision }}
        <EverHavenButton variant="outline" @click="done">{{ t('common.refresh') }}</EverHavenButton>
      </p>
      <form.Field name="reason" v-slot="{ field }">
        <EverHavenFormField
          :id="'uom-reason-' + record.id"
          :label="t('masterdata.uom.reason')"
          required
          v-slot="{ id }"
        >
          <EverHavenInput
            :id="id"
            :model-value="field.state.value"
            :disabled="!!uncertain"
            required
            :maxlength="500"
            @update:model-value="field.handleChange"
          />
        </EverHavenFormField>
      </form.Field>
      <p v-if="problem" role="alert">{{ problem }}</p>
      <EverHavenButton v-if="uncertain" variant="outline" :disabled="pending" @click="recover">{{
        t('masterdata.uom.check_receipt')
      }}</EverHavenButton>
    </form>
    <template #footer>
      <EverHavenButton variant="outline" :disabled="busy || pending" @click="close">{{
        t('common.close')
      }}</EverHavenButton>
      <EverHavenButton
        v-if="mode !== 'history'"
        type="submit"
        :form="'uom-action-' + record.id"
        :disabled="!canRun || busy"
        >{{ t('masterdata.uom.' + mode) }}</EverHavenButton
      >
    </template>
  </EverHavenModal>
</template>
