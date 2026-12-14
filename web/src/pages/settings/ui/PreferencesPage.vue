<script setup lang="ts">
import { EverHavenSuccessToast } from '@/shared/ui/management'
import { computed, ref, shallowRef, watch } from 'vue'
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
  type PreferenceView,
} from '@/shared/preferences'
import { EverHavenButton, EverHavenSelect } from '@/shared/ui'

const props = defineProps<{ system?: boolean }>()
const { t, supportedLocales, locale } = useLocale()
const session = useAuthSessionStore()
const client = useQueryClient()
const query = props.system
  ? {
      queryKey: ['preferences', 'defaults'],
      queryFn: ({ signal }: { signal: AbortSignal }) =>
        apiRequest('get', '/system/preferences/defaults', { signal }),
    }
  : personalPreferencesQuery
const {
  data,
  error: queryError,
  isError,
  refetch,
} = useQuery({ ...query, refetchOnWindowFocus: false })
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
const groups = [
  {
    title: 'preferences.group.regional',
    fields: ['locale', 'timeZone', 'dateFormat', 'timeFormat', 'numberFormat'],
  },
  { title: 'preferences.group.appearance', fields: ['theme', 'density'] },
  { title: 'preferences.group.data', fields: ['defaultPageSize'] },
] satisfies { title: string; fields: Field[] }[]
const fieldList = groups.flatMap((group) => group.fields)
const sections = props.system ? [{ title: '', fields: fieldList }] : groups
const draft = ref<PreferenceValues>({})
const baseline = shallowRef<PreferenceView>()
const dirty = ref(new Set<Field>())
const changed = computed(() => dirty.value.size > 0)
const failure = ref('')
const blocked = ref(false)
const stale = ref(false)
const latest = shallowRef<PreferenceView>()
const reloading = ref(false)
const violations = ref<readonly { field: string; message: string }[]>([])
const success = ref('')
const canSave = computed(() => !!data.value && changed.value)

function loadDraft(value: PreferenceView) {
  baseline.value = value
  draft.value = { ...value.overrides }
  dirty.value.clear()
}

watch(
  data,
  (value) => {
    if (value && !changed.value && !blocked.value) loadDraft(value)
  },
  { immediate: true },
)

function displayedValue(field: Field) {
  return draft.value[field] ?? (props.system ? '' : (baseline.value?.effective[field] ?? ''))
}

function edit(field: Field, value: string) {
  violations.value = violations.value.filter((violation) => violation.field !== field)
  const original = baseline.value?.overrides[field] ?? null
  const effective = baseline.value?.effective[field]
  const selected = value === '' ? null : field === 'defaultPageSize' ? Number(value) : value
  // 回到原来显示的继承值时，恢复草稿中的空覆盖。
  const next = !props.system && original === null && selected === effective ? null : selected
  if (field === 'defaultPageSize') draft.value.defaultPageSize = next === null ? null : Number(next)
  else draft.value[field] = next === null ? null : String(next)
  if (next === original) dirty.value.delete(field)
  else dirty.value.add(field)
}

const formatExample = new Date('2026-12-11T18:45:00Z')

function exampleLabel(field: Field, value: string | number) {
  const previewLocale = props.system
    ? (draft.value.locale ?? baseline.value?.effective.locale ?? locale.value)
    : locale.value
  if (field === 'dateFormat') {
    return new Intl.DateTimeFormat(previewLocale, {
      timeZone: 'UTC',
      dateStyle: value === 'short' || value === 'long' ? value : 'medium',
    }).format(formatExample)
  }
  if (field === 'timeFormat') {
    const example = new Intl.DateTimeFormat(previewLocale, {
      timeZone: 'UTC',
      timeStyle: 'short',
      hourCycle: value === 'h12' || value === 'h23' ? value : undefined,
    }).format(formatExample)
    return value === 'locale' ? t('preferences.option.locale') + ' · ' + example : example
  }
  if (field === 'numberFormat') {
    const example = new Intl.NumberFormat(previewLocale, {
      useGrouping: value !== 'ungrouped',
      minimumFractionDigits: 2,
    }).format(12345.67)
    return value === 'locale' ? t('preferences.option.locale') + ' · ' + example : example
  }
  if (field === 'theme' && value === 'system') return t('preferences.theme.device')
  return label(field, value)
}

function label(field: Field, value: string | number) {
  if (field === 'locale')
    return (
      supportedLocales.value.find((language) => language.localeCode === value)?.nativeName ?? value
    )
  if (field === 'timeZone' || field === 'defaultPageSize') return value
  return t(field === 'theme' ? `theme.${value}` : `preferences.option.${value}`)
}

function presetLabel(field: Field) {
  // 仅当接口确认企业没有自定义值时，生效值才是 WMS 预设。
  const snapshot = baseline.value
  const preset = snapshot?.effective[field]
  return snapshot?.overrides[field] == null && preset != null
    ? t('preferences.company.presetvalue', [exampleLabel(field, preset)])
    : t('preferences.company.restorepreset')
}

const choices = computed(() =>
  Object.fromEntries(
    fieldList.map((field) => {
      const available = options.data.value?.[fields[field]] ?? []
      const stored = displayedValue(field)
      return [
        field,
        [
          ...(props.system && field !== 'locale' ? [{ label: presetLabel(field), value: '' }] : []),
          ...(stored !== '' && !available.some((value) => value === stored)
            ? [{ label: String(stored), value: stored, disabled: true }]
            : []),
          ...available.map((value) => ({ label: String(exampleLabel(field, value)), value })),
        ],
      ] as const
    }),
  ),
)

const errorsByField = computed(() =>
  Object.fromEntries(
    fieldList.map((field) => [field, violations.value.filter((error) => error.field === field)]),
  ),
)

const mutation = useMutation({
  mutationFn: async (action: 'save' | 'reset') => {
    const generation = session.generation
    const signal = session.signal()
    const expectedVersion = baseline.value?.version ?? null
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
    loadDraft(saved)
    client.setQueryData(query.queryKey, saved)
    try {
      const active = props.system ? await client.fetchQuery(personalPreferencesQuery) : saved
      await applyPreferences(active.effective, signal, changedFields)
      success.value = t('preferences.saved')
    } catch {
      if (!signal.aborted) {
        success.value = t('preferences.saved')
        failure.value = t('preferences.loadFailed')
      }
    }
  },
  onError: (error) => {
    blocked.value = needsReload(error)
    stale.value = error instanceof ApiError && error.code === 'DATA_VERSION_CONFLICT'
    latest.value = undefined
    violations.value = error instanceof ApiError && !blocked.value ? error.violations : []
    if (
      !violations.value.length ||
      violations.value.some(({ field }) => !fieldList.some((name) => name === field))
    ) {
      failure.value = requestFeedback(error, true)
    }
  },
})

function save(action: 'save' | 'reset') {
  if (mutation.isPending.value || reloading.value || blocked.value) return
  if (action === 'save' && !canSave.value) return
  failure.value = ''
  success.value = ''
  violations.value = []
  mutation.mutate(action)
}

async function reload() {
  if (reloading.value || mutation.isPending.value) return
  reloading.value = true
  const signal = session.signal()
  try {
    const [updated, available] = await Promise.all([refetch(), options.refetch()])
    if (signal.aborted) return
    if (updated.error || available.error || !updated.data) {
      failure.value = requestFeedback(updated.error ?? available.error)
      return
    }
    if (blocked.value) {
      latest.value = updated.data
      return
    }
    const active = props.system ? await client.fetchQuery(personalPreferencesQuery) : updated.data
    await applyPreferences(active.effective, signal)
    if (signal.aborted) return
    loadDraft(updated.data)
    blocked.value = false
    failure.value = ''
    violations.value = []
  } catch {
    if (!signal.aborted) failure.value = t('preferences.loadFailed')
  } finally {
    reloading.value = false
  }
}
function confirmLatest() {
  if (!stale.value || !latest.value) return
  const current = latest.value
  const previousDraft = { ...draft.value }
  const pending = [...dirty.value]
  loadDraft(current)
  for (const field of pending) {
    const value = previousDraft[field]
    if ((value ?? null) === (current.overrides[field] ?? null)) continue
    if (field === 'defaultPageSize')
      draft.value.defaultPageSize = value == null ? null : Number(value)
    else draft.value[field] = value == null ? null : String(value)
    dirty.value.add(field)
  }
  blocked.value = stale.value = false
  latest.value = undefined
  failure.value = ''
  violations.value = []
}
</script>

<template>
  <section
    class="preferences-page mx-auto w-full max-w-3xl rounded-lg border border-border bg-surface"
    :class="system ? 'p-6' : 'preferences-page--personal'"
    aria-labelledby="preferences-title"
  >
    <h1 id="preferences-title" class="preferences-title text-page-title font-semibold">
      {{ t(system ? 'navigation.preferences-defaults' : 'navigation.preferences') }}
    </h1>
    <p v-if="system" class="mt-2 mb-6 text-sm text-muted-foreground">
      {{ t('preferences.company.description') }}
    </p>
    <p v-if="isError || options.isError.value" class="preferences-feedback" role="alert">
      {{ requestFeedback(queryError ?? options.error.value) }}
    </p>
    <form
      v-if="data && options.data.value"
      :class="system ? 'everhaven-form-section' : 'preferences-form'"
      @submit.prevent="save('save')"
    >
      <div
        v-for="group in sections"
        :key="group.title"
        :class="{ 'preferences-group': !system, 'everhaven-form-section': system }"
      >
        <h2 v-if="group.title" class="preferences-group__title">{{ t(group.title) }}</h2>
        <div
          v-for="field in group.fields"
          :key="field"
          :class="
            system ? 'grid gap-2 sm:grid-cols-[12rem_1fr] sm:items-center' : 'preferences-field'
          "
        >
          <label :for="`preference-${field}`">{{ t(`preferences.${field}`) }}</label>
          <div class="preferences-field__control">
            <EverHavenSelect
              :id="`preference-${field}`"
              :model-value="displayedValue(field)"
              :options="choices[field] ?? []"
              :disabled="mutation.isPending.value || reloading"
              :aria-invalid="errorsByField[field]?.length ? true : undefined"
              :aria-describedby="
                errorsByField[field]?.length ? `preference-${field}-errors` : undefined
              "
              @update:model-value="edit(field, $event)"
            />
            <div
              v-if="errorsByField[field]?.length"
              :id="`preference-${field}-errors`"
              class="preferences-field__error"
              role="alert"
            >
              <p v-for="violation in errorsByField[field]" :key="violation.message">
                {{ violation.message }}
              </p>
            </div>
          </div>
        </div>
      </div>
      <div class="everhaven-form-actions" :class="{ 'preference-actions': !system }">
        <EverHavenButton
          v-if="!system"
          type="button"
          variant="outline"
          :disabled="mutation.isPending.value || reloading || blocked"
          @click="save('reset')"
          >{{ t('preferences.reset') }}</EverHavenButton
        >
        <EverHavenButton
          type="submit"
          :disabled="!canSave || mutation.isPending.value || reloading || blocked"
          >{{ t('common.save') }}</EverHavenButton
        >
      </div>
    </form>
    <p v-else-if="!isError && !options.isError.value" class="preferences-feedback">
      {{ t('common.loading') }}
    </p>
    <EverHavenSuccessToast :message="success" />
    <p v-if="failure" class="preferences-feedback text-destructive" role="alert">{{ failure }}</p>
    <div v-if="failure || isError || options.isError.value" class="preferences-feedback">
      <EverHavenButton
        variant="outline"
        :disabled="reloading || mutation.isPending.value"
        @click="reload"
      >
        {{ t(blocked ? 'ux.write.readLatest' : 'common.reload') }}
      </EverHavenButton>
      <dl v-if="latest" class="my-3 grid gap-1">
        <dt>{{ t('ux.write.latestFields') }}</dt>
        <dd v-for="field in fieldList" :key="field">
          {{ t('preferences.' + field) }} ·
          {{
            latest.effective[field] == null
              ? '—'
              : system && latest.overrides[field] == null && field !== 'locale'
                ? t('preferences.company.presetvalue', [
                    exampleLabel(field, latest.effective[field]!),
                  ])
                : exampleLabel(field, latest.effective[field]!)
          }}
        </dd>
      </dl>
      <EverHavenButton v-if="latest && stale" variant="outline" @click="confirmLatest">
        {{ t('ux.write.confirmLatest') }}
      </EverHavenButton>
      <p v-if="blocked && !stale">{{ t('ux.write.checkPreferences') }}</p>
    </div>
  </section>
</template>

<style scoped>
.preferences-page--personal {
  --preferences-inset: var(--everhaven-layout-page-gutter);
}

.preferences-page--personal .preferences-title {
  padding: var(--preferences-inset) var(--preferences-inset) 0;
}

.preferences-group {
  display: grid;
  gap: var(--everhaven-toolbar-gap);
  padding: var(--everhaven-space-5) var(--preferences-inset);
}

.preferences-group + .preferences-group {
  border-top: 1px solid var(--everhaven-color-border);
}

.preferences-group__title {
  color: var(--everhaven-color-text-primary);
  font-size: var(--everhaven-font-size-md);
  font-weight: 650;
  line-height: var(--everhaven-line-height-md);
}

.preferences-field {
  display: grid;
  grid-template-columns: minmax(8rem, 11rem) minmax(0, 25rem);
  align-items: start;
  gap: var(--everhaven-space-3);
}

.preferences-field > label {
  display: flex;
  min-height: var(--everhaven-control-height-default);
  align-items: center;
  font-weight: 550;
}

.preferences-field__control {
  min-width: 0;
}

.preferences-page--personal :deep(.everhaven-select-trigger) {
  scroll-margin-bottom: calc(var(--everhaven-control-height-default) + var(--everhaven-space-8));
}

.preferences-field__error {
  margin-top: var(--everhaven-space-1);
  color: var(--everhaven-color-text-secondary);
  font-size: var(--everhaven-font-size-sm);
  line-height: var(--everhaven-line-height-xs);
  overflow-wrap: anywhere;
}

.preferences-field__error {
  color: var(--everhaven-color-danger);
}

.preference-actions {
  position: sticky;
  z-index: 1;
  bottom: 0;
  padding: var(--everhaven-toolbar-gap) var(--preferences-inset);
  border-top: 1px solid var(--everhaven-color-border);
  border-radius: 0 0 var(--everhaven-radius-surface) var(--everhaven-radius-surface);
  background: var(--everhaven-color-bg-surface);
}

.preferences-feedback {
  margin: var(--everhaven-space-3) var(--preferences-inset, 0);
}

@media (max-width: 39.999rem) {
  .preferences-field {
    grid-template-columns: minmax(0, 1fr);
    gap: var(--everhaven-space-1);
  }

  .preferences-field > label {
    min-height: 0;
  }
}
</style>
