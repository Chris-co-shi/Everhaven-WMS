<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useMutation, useQuery, useQueryClient } from '@tanstack/vue-query'
import {
  ApiError,
  apiRequest,
  needsReload,
  requestFeedback,
  type Input,
  type Payload,
} from '@/shared/api'
import { useAuthSessionStore } from '@/shared/auth'
import { useLocale } from '@/shared/i18n'
import {
  applyPreferences,
  personalPreferencesQuery,
  type PreferenceValues,
} from '@/shared/preferences'
import { EverHavenButton } from '@/shared/ui'

const props = defineProps<{ system?: boolean }>()
const { t, supportedLocales } = useLocale()
const session = useAuthSessionStore()
const client = useQueryClient()
const query = props.system
  ? {
      queryKey: ['preferences', 'defaults'],
      queryFn: ({ signal }: { signal: AbortSignal }) =>
        apiRequest('get', '/system/preferences/defaults', { signal }),
    }
  : personalPreferencesQuery
const { data, isError, refetch } = useQuery({ ...query, refetchOnWindowFocus: false })
const options = useQuery({
  queryKey: ['preferences', 'options'],
  queryFn: ({ signal }) => apiRequest('get', '/system/preferences/options', { signal }),
})
type Change = Input<'patch', '/system/preferences/me'>
type Field = keyof PreferenceValues
type Options = Payload<'get', '/system/preferences/options'>
const fields = {
  locale: 'locales',
  timeZone: 'timeZones',
  dateFormat: 'dateFormats',
  timeFormat: 'timeFormats',
  numberFormat: 'numberFormats',
  theme: 'themes',
  density: 'densities',
  defaultPageSize: 'pageSizes',
} satisfies Record<Field, keyof Options>
const fieldList: Field[] = [
  'locale',
  'timeZone',
  'dateFormat',
  'timeFormat',
  'numberFormat',
  'theme',
  'density',
  'defaultPageSize',
]
const draft = ref<PreferenceValues>({})
const version = ref<string | null>(null)
const dirty = ref(new Set<Field>())
const changed = computed(() => dirty.value.size > 0)
const failure = ref('')
const blocked = ref(false)
const reloading = ref(false)
const violations = ref<readonly { field: string; message: string }[]>([])
const notice = ref('')
const canSave = computed(() => !!data.value && changed.value)

watch(
  data,
  (value) => {
    if (value && !changed.value) {
      draft.value = { ...value.overrides }
      version.value = value.version
    }
  },
  { immediate: true },
)

function edit(field: Field, event: Event) {
  if (!(event.target instanceof HTMLSelectElement)) return
  const value = event.target.value
  if (field === 'defaultPageSize') draft.value.defaultPageSize = value ? Number(value) : null
  else draft.value[field] = value || null
  if ((draft.value[field] ?? null) === (data.value?.overrides[field] ?? null))
    dirty.value.delete(field)
  else dirty.value.add(field)
}

function label(field: Field, value: string | number) {
  if (field === 'locale')
    return (
      supportedLocales.value.find((language) => language.localeCode === value)?.nativeName ?? value
    )
  if (field === 'timeZone' || field === 'defaultPageSize') return value
  return t(field === 'theme' ? `theme.${value}` : `preferences.option.${value}`)
}

const mutation = useMutation({
  mutationFn: async (action: 'save' | 'reset') => {
    const generation = session.generation
    const signal = session.signal()
    const expectedVersion = version.value
    const inherit = [...dirty.value].filter((field) => draft.value[field] === null)
    const values: PreferenceValues = Object.fromEntries(
      [...dirty.value]
        .filter((field) => draft.value[field] != null)
        .map((field) => [field, draft.value[field]]),
    )
    const changedFields = new Set<Field>(
      props.system ? [] : action === 'reset' ? fieldList : dirty.value,
    )
    const patch: Change = { expectedVersion, values, inherit }
    const saved =
      action === 'reset'
        ? await apiRequest('post', '/system/preferences/me/reset', {
            data: { expectedVersion },
            signal,
          })
        : props.system
          ? await apiRequest('patch', '/system/preferences/defaults', { data: patch, signal })
          : await apiRequest('patch', '/system/preferences/me', { data: patch, signal })
    if (generation !== session.generation) return
    dirty.value.clear()
    draft.value = { ...saved.overrides }
    version.value = saved.version
    client.setQueryData(query.queryKey, saved)
    notice.value = t('preferences.saved')
    try {
      const active = props.system ? await client.fetchQuery(personalPreferencesQuery) : saved
      await applyPreferences(active.effective, signal, changedFields)
      notice.value = t('preferences.saved')
    } catch {
      if (!signal.aborted) failure.value = t('preferences.loadFailed')
    }
  },
  onError: (error) => {
    blocked.value = needsReload(error)
    failure.value = requestFeedback(error, true)
    if (error instanceof ApiError) violations.value = error.violations
  },
})

function save(action: 'save' | 'reset') {
  if (mutation.isPending.value || reloading.value || blocked.value) return
  if (action === 'save' && !canSave.value) return
  failure.value = ''
  notice.value = ''
  violations.value = []
  mutation.mutate(action)
}

async function reload() {
  if (reloading.value || mutation.isPending.value) return
  reloading.value = true
  const signal = session.signal()
  try {
    const [updated, available] = await Promise.all([refetch(), options.refetch()])
    if (updated.error || available.error || !updated.data || signal.aborted) return
    const active = props.system ? await client.fetchQuery(personalPreferencesQuery) : updated.data
    await applyPreferences(active.effective, signal)
    if (signal.aborted) return
    draft.value = { ...updated.data.overrides }
    version.value = updated.data.version
    dirty.value.clear()
    blocked.value = false
    failure.value = ''
    violations.value = []
  } catch {
    if (!signal.aborted) failure.value = t('preferences.loadFailed')
  } finally {
    reloading.value = false
  }
}
</script>

<template>
  <section class="mx-auto w-full max-w-3xl rounded-lg border border-border bg-surface p-6">
    <h1 class="mb-6 text-page-title font-semibold">
      {{ t(system ? 'navigation.preferences-defaults' : 'navigation.preferences') }}
    </h1>
    <p v-if="isError || options.isError.value" role="alert">{{ t('preferences.loadFailed') }}</p>
    <form
      v-if="data && options.data.value"
      class="everhaven-form-section"
      @submit.prevent="save('save')"
    >
      <div
        v-for="field in fieldList"
        :key="field"
        class="grid gap-2 sm:grid-cols-[12rem_1fr] sm:items-center"
      >
        <label :for="`preference-${field}`">{{ t(`preferences.${field}`) }}</label>
        <div>
          <select
            :id="`preference-${field}`"
            class="everhaven-ui-select w-full"
            :value="draft[field] ?? ''"
            :disabled="mutation.isPending.value || reloading"
            @change="edit(field, $event)"
          >
            <option value="">{{ t('preferences.inherit') }}</option>
            <option
              v-if="
                draft[field] != null &&
                !options.data.value[fields[field]].some((value) => value === draft[field])
              "
              :value="draft[field]"
              disabled
            >
              {{ draft[field] }}
            </option>
            <option v-for="value in options.data.value[fields[field]]" :key="value" :value="value">
              {{ label(field, value) }}
            </option>
          </select>
          <div
            v-if="!changed && data.effective[field] != null && draft[field] == null"
            class="mt-1 text-sm opacity-75"
          >
            {{ label(field, data.effective[field]) }}
          </div>
          <p
            v-for="violation in violations.filter((entry) => entry.field === field)"
            :key="violation.message"
            role="alert"
          >
            {{ violation.message }}
          </p>
        </div>
      </div>
      <div class="everhaven-form-actions">
        <EverHavenButton
          type="submit"
          :disabled="!canSave || mutation.isPending.value || reloading || blocked"
          >{{ t('common.save') }}</EverHavenButton
        >
        <EverHavenButton
          v-if="!system"
          type="button"
          variant="outline"
          :disabled="mutation.isPending.value || reloading || blocked"
          @click="save('reset')"
          >{{ t('preferences.reset') }}</EverHavenButton
        >
      </div>
    </form>
    <p v-else-if="!isError && !options.isError.value">{{ t('common.loading') }}</p>
    <p v-if="notice" class="mt-3" role="status">{{ notice }}</p>
    <p v-if="failure" class="mt-3" role="alert">{{ failure }}</p>
    <EverHavenButton
      v-if="failure || isError || options.isError.value"
      class="mt-3"
      variant="outline"
      :disabled="reloading || mutation.isPending.value"
      @click="reload"
      >{{ t('common.reload') }}</EverHavenButton
    >
  </section>
</template>
