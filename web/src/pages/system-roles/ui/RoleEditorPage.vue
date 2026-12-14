<script setup lang="ts">
import { useForm } from '@tanstack/vue-form'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { computed, onScopeDispose, ref, shallowRef, watch } from 'vue'
import { useRouter } from 'vue-router'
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
  focusAfterRender,
  submitWithFocus,
} from '@/shared/ui'
import { EverHavenManagementHeader, EverHavenModal } from '@/shared/ui/management'
import RolePermissionPicker from './RolePermissionPicker.vue'

type RoleDetail = Payload<'get', '/auth/admin/roles/{roleId}'>
const props = defineProps<{ roleId?: string }>()
const { t } = useLocale()
const router = useRouter()
const session = useAuthSessionStore()
const client = useQueryClient()
const canWrite = computed(() => session.can(props.roleId ? 'auth:role:update' : 'auth:role:create'))
const catalog = useQuery({
  queryKey: ['system-role-assignable-permissions'],
  enabled: canWrite,
  queryFn: ({ signal }) => apiRequest('get', '/auth/admin/permissions', { signal }),
})
const currentRole = useQuery({
  queryKey: computed(() => ['system-role-detail', props.roleId] as const),
  enabled: computed(() => !!props.roleId && canWrite.value),
  queryFn: ({ signal, queryKey: [, roleId] }) =>
    apiRequest('get', '/auth/admin/roles/{roleId}', { signal, path: { roleId: roleId ?? '' } }),
})
const baseline = shallowRef<RoleDetail>()
const latest = shallowRef<RoleDetail>()
const loaded = ref(false)
const reviewing = ref(false)
const saving = ref(false)
const checking = ref(false)
const stopped = ref<'conflict' | 'unknown' | 'permission'>()
const feedback = ref('')
const fields = ['code', 'name', 'permissionCodes'] as const
const fieldErrors = ref<Partial<Record<(typeof fields)[number], string>>>({})
const editor = ref<HTMLFormElement>()

let active = true
onScopeDispose(() => (active = false))

const defaults = { code: '', name: '', permissionCodes: [] as string[] }
const form = useForm({
  defaultValues: defaults,
  onSubmit: async ({ value }) => {
    if (!canSave.value || reviewing.value) return
    if (baseline.value && changedPermissions.value) reviewing.value = true
    else await save(value)
  },
})
function updateText(field: 'code' | 'name', value: string) {
  form.setFieldValue(field, value)
  delete fieldErrors.value[field]
}

function updatePermissions(value: string[]) {
  form.setFieldValue('permissionCodes', value)
  delete fieldErrors.value.permissionCodes
}

const draft = form.useStore((state) => state.values)
const nameByCode = computed(
  () => new Map(catalog.data.value?.map(({ code, name }) => [code, name])),
)
const added = computed(() =>
  difference(draft.value.permissionCodes, baseline.value?.permissionCodes ?? []),
)
const removed = computed(() =>
  difference(baseline.value?.permissionCodes ?? [], draft.value.permissionCodes),
)
const changedPermissions = computed(() => added.value.length > 0 || removed.value.length > 0)
const latestAdded = computed(() =>
  latest.value
    ? difference(latest.value.permissionCodes, baseline.value?.permissionCodes ?? [])
    : [],
)
const latestRemoved = computed(() =>
  latest.value
    ? difference(baseline.value?.permissionCodes ?? [], latest.value.permissionCodes)
    : [],
)
const editable = computed(() => loaded.value && (baseline.value?.apiManaged ?? true))
const disabled = computed(
  () => !canWrite.value || saving.value || checking.value || !!stopped.value,
)
const canSave = computed(
  () =>
    editable.value &&
    catalog.isSuccess.value &&
    !disabled.value &&
    !!draft.value.code.trim() &&
    !!draft.value.name.trim() &&
    (baseline.value
      ? changedPermissions.value || draft.value.name.trim() !== baseline.value.name
      : draft.value.permissionCodes.length > 0),
)

function difference(values: string[], against: string[]) {
  const excluded = new Set(against)
  return values.filter((code) => !excluded.has(code))
}

watch(
  () => props.roleId,
  () => {
    loaded.value = !props.roleId
    baseline.value = latest.value = undefined
    reviewing.value = saving.value = checking.value = false
    stopped.value = undefined
    feedback.value = ''
    fieldErrors.value = {}
    form.reset(defaults)
  },
  { immediate: true },
)
watch(
  [currentRole.data, currentRole.isFetching, currentRole.isError, loaded],
  ([role, fetching, failed, ready]) => {
    if (ready || fetching || failed || !role || role.id !== props.roleId) return
    baseline.value = role
    form.reset({ code: role.code, name: role.name, permissionCodes: role.permissionCodes })
    loaded.value = true
  },
  { immediate: true },
)
watch(canWrite, (allowed) => {
  if (!allowed && loaded.value) {
    stopped.value = 'permission'
    reviewing.value = false
  }
})

async function save(value: typeof defaults) {
  if (!canSave.value) return
  const role = baseline.value
  const roleId = props.roleId
  saving.value = true
  feedback.value = ''
  fieldErrors.value = {}
  try {
    const payload = { name: value.name.trim(), permissionCodes: [...value.permissionCodes] }
    const saved = role
      ? await apiRequest('put', '/auth/admin/roles/{roleId}', {
          path: { roleId: role.id },
          data: { ...payload, version: role.version },
        })
      : await apiRequest('post', '/auth/admin/roles', {
          data: { ...payload, code: value.code.trim() },
        })
    void client.invalidateQueries({ queryKey: ['system-roles'] })
    void client.invalidateQueries({ queryKey: ['system-role-detail', saved.id] })
    if (active && props.roleId === roleId) {
      // 离开成功表单用 replace，避免浏览器返回再次打开已提交的草稿。
      await router.replace({ name: 'roles', query: { role: saved.id } })
    }
  } catch (cause) {
    if (!active || props.roleId !== roleId) return
    const result = formFeedback(
      cause,
      role ? ['name', 'permissionCodes'] : fields,
      cause instanceof ApiError && cause.code === 'AUTH_ROLE_PERMISSION_NOT_ASSIGNABLE'
        ? 'permissionCodes'
        : undefined,
    )
    feedback.value = result.message
    fieldErrors.value = result.fieldErrors
    if (!canWrite.value) stopped.value = 'permission'
    else if (cause instanceof ApiError && cause.code === 'DATA_VERSION_CONFLICT') {
      stopped.value = 'conflict'
    } else if (needsReload(cause)) stopped.value = 'unknown'
  } finally {
    if (active && props.roleId === roleId) {
      reviewing.value = false
      saving.value = false
    }
  }
}

async function confirmSave() {
  await save(draft.value)
  await focusAfterRender(
    editor.value ?? null,
    '[aria-invalid="true"], [role="alert"][tabindex="-1"]',
  )
}

async function readLatest() {
  if (stopped.value !== 'conflict' || checking.value) return
  const roleId = props.roleId
  checking.value = true
  const result = await currentRole.refetch()
  if (!active || props.roleId !== roleId) return
  checking.value = false
  if (result.isSuccess && result.data.apiManaged) latest.value = result.data
  else if (result.isError) feedback.value = requestFeedback(result.error)
}

function continueFromLatest() {
  const current = latest.value
  const previous = baseline.value
  if (!current || !previous || stopped.value !== 'conflict' || !canWrite.value) return
  // 只把本次增减应用到新版本，保留另一管理员改动的其余权限。
  const edited = new Set([...difference(current.permissionCodes, removed.value), ...added.value])
  const name = draft.value.name.trim() === previous.name ? current.name : draft.value.name
  baseline.value = current
  form.reset({ code: current.code, name, permissionCodes: [...edited] })
  latest.value = undefined
  stopped.value = undefined
  feedback.value = ''
}
</script>

<template>
  <section class="grid gap-4" aria-labelledby="role-editor-title">
    <EverHavenManagementHeader
      title-id="role-editor-title"
      :title="t(roleId ? 'system.role.edit' : 'system.role.create')"
    >
      <template #actions>
        <EverHavenButton
          variant="outline"
          :disabled="saving"
          @click="router.replace({ name: 'roles', query: roleId ? { role: roleId } : {} })"
          >{{ t('system.role.back') }}</EverHavenButton
        >
      </template>
    </EverHavenManagementHeader>

    <p v-if="!canWrite || stopped === 'permission'" role="alert">
      {{ t('system.write.permissionlost') }}
    </p>
    <p v-else-if="currentRole.isError.value && !loaded" role="alert">
      {{ requestFeedback(currentRole.error.value) }}
    </p>
    <p v-else-if="!loaded" role="status">{{ t('common.loading') }}</p>
    <p v-else-if="!editable" role="alert">{{ t('system.role.builtin') }}</p>

    <form
      v-if="editable && (canWrite || stopped === 'permission')"
      ref="editor"
      class="grid gap-4"
      @submit.prevent="submitWithFocus($event, form.handleSubmit)"
    >
      <div class="grid gap-4 rounded-lg border border-border bg-card p-4 sm:grid-cols-2">
        <EverHavenFormField
          id="role-code"
          :label="t('system.role.code')"
          required
          :error="fieldErrors.code"
          v-slot="{ id, invalid, describedBy }"
        >
          <EverHavenInput
            :id="id"
            :aria-invalid="invalid"
            :aria-describedby="describedBy"
            :model-value="draft.code"
            :readonly="!!roleId"
            :disabled="disabled"
            :maxlength="64"
            @update:model-value="updateText('code', $event)"
          />
        </EverHavenFormField>
        <EverHavenFormField
          id="role-name"
          :label="t('system.role.name')"
          required
          :error="fieldErrors.name"
          v-slot="{ id, invalid, describedBy }"
        >
          <EverHavenInput
            :id="id"
            :aria-invalid="invalid"
            :aria-describedby="describedBy"
            :model-value="draft.name"
            :disabled="disabled"
            :maxlength="128"
            @update:model-value="updateText('name', $event)"
          />
        </EverHavenFormField>
      </div>

      <h2 class="text-lg font-semibold">{{ t('system.role.permissions') }}</h2>
      <p v-if="catalog.isError.value" role="alert">{{ requestFeedback(catalog.error.value) }}</p>
      <p v-else-if="catalog.isPending.value" role="status">{{ t('common.loading') }}</p>
      <RolePermissionPicker
        v-else
        :model-value="draft.permissionCodes"
        :permissions="catalog.data.value ?? []"
        :disabled="disabled"
        @update:model-value="updatePermissions"
      />

      <p
        v-if="fieldErrors.permissionCodes"
        role="alert"
        tabindex="-1"
        class="text-sm text-destructive"
      >
        {{ fieldErrors.permissionCodes }}
      </p>
      <p
        v-if="feedback && stopped !== 'permission'"
        role="alert"
        tabindex="-1"
        class="text-destructive"
      >
        {{ feedback }}
      </p>
      <div
        v-if="stopped === 'conflict'"
        class="grid gap-3 rounded-lg border border-border bg-card p-4"
      >
        <EverHavenButton
          variant="outline"
          :loading="checking"
          class="justify-self-start"
          @click="readLatest"
        >
          {{ t('ux.write.readLatest') }}
        </EverHavenButton>
        <div v-if="latest" class="grid gap-2">
          <h3 class="font-medium">{{ t('system.role.latestchanges') }}</h3>
          <p>{{ t('system.role.name') }} · {{ latest.name }}</p>
          <p v-if="latestAdded.length">
            {{ t('system.role.added') }} ·
            {{ latestAdded.map((code) => nameByCode.get(code) ?? code).join('、') }}
          </p>
          <p v-if="latestRemoved.length">
            {{ t('system.role.removed') }} ·
            {{ latestRemoved.map((code) => nameByCode.get(code) ?? code).join('、') }}
          </p>
          <EverHavenButton variant="outline" class="justify-self-start" @click="continueFromLatest">
            {{ t('ux.write.confirmLatest') }}
          </EverHavenButton>
        </div>
      </div>
      <div class="flex justify-end">
        <EverHavenButton type="submit" :disabled="!canSave" :loading="saving">
          {{ t('common.save') }}
        </EverHavenButton>
      </div>
    </form>

    <EverHavenModal
      :open="reviewing"
      :title="t('system.role.reviewchanges')"
      :description="t('system.role.reviewimpact')"
      :close-label="t('common.cancel')"
      :busy="saving"
      @close="reviewing = false"
    >
      <div class="grid gap-4 sm:grid-cols-2">
        <div
          v-for="group in [
            { key: 'added', codes: added },
            { key: 'removed', codes: removed },
          ]"
          :key="group.key"
        >
          <h3 class="font-semibold">{{ t('system.role.' + group.key) }}</h3>
          <ul v-if="group.codes.length" class="mt-2 grid gap-1">
            <li v-for="code in group.codes" :key="code">{{ nameByCode.get(code) ?? code }}</li>
          </ul>
          <p v-else class="mt-2 text-muted-foreground">—</p>
        </div>
      </div>
      <template #footer>
        <EverHavenButton variant="outline" :disabled="saving" @click="reviewing = false">
          {{ t('common.cancel') }}
        </EverHavenButton>
        <EverHavenButton :disabled="!canSave" :loading="saving" @click="confirmSave">
          {{ t('system.role.confirmsave') }}
        </EverHavenButton>
      </template>
    </EverHavenModal>
  </section>
</template>
