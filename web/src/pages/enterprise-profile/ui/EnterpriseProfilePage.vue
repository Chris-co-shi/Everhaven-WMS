<script setup lang="ts">
import { useForm } from '@tanstack/vue-form'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { computed, ref, watch } from 'vue'
import { apiRequest, needsReload, requestFeedback } from '@/shared/api'
import { useAuthSessionStore } from '@/shared/auth'
import { useLocale } from '@/shared/i18n'
import { EverHavenButton, EverHavenFormField, EverHavenInput } from '@/shared/ui'
import { EverHavenManagementHeader, EverHavenSuccessToast } from '@/shared/ui/management'

const { t } = useLocale()
const session = useAuthSessionStore()
const client = useQueryClient()
const key = ['system-enterprise']
const query = useQuery({
  queryKey: key,
  queryFn: ({ signal }) => apiRequest('get', '/system/enterprise', { signal }),
})
const writeAllowed = computed(() => session.can('system:enterprise:write'))
const blocked = ref(false)
const message = ref('')
const success = ref('')
const form = useForm({
  defaultValues: { name: '', shortName: '' },
  onSubmit: async ({ value }) => {
    const current = query.data.value
    if (!current || !writeAllowed.value || blocked.value) return
    message.value = ''
    success.value = ''
    try {
      const saved = await apiRequest('put', '/system/enterprise', {
        data: {
          version: current.version,
          name: value.name.trim(),
          shortName: value.shortName.trim() || null,
        },
      })
      client.setQueryData(key, saved)
      form.reset({ name: saved.name ?? '', shortName: saved.shortName ?? '' })
      success.value = t('system.account.saved')
    } catch (cause) {
      message.value = requestFeedback(cause, true)
      blocked.value = needsReload(cause)
    }
  },
})
const fields = ['name', 'shortName'] as const
const draft = form.useStore((state) => state.values)
const pending = form.useStore((state) => state.isSubmitting)
const dirty = form.useStore((state) => state.isDirty)
watch(
  query.data,
  (record) => {
    if (record && !dirty.value)
      form.reset({ name: record.name ?? '', shortName: record.shortName ?? '' })
  },
  { immediate: true },
)

async function acknowledgeLatest() {
  const result = await query.refetch()
  if (!result.isSuccess) return
  if (!dirty.value)
    form.reset({ name: result.data.name ?? '', shortName: result.data.shortName ?? '' })
  message.value = ''
  blocked.value = false
}
</script>

<template>
  <section class="mx-auto grid w-full max-w-3xl gap-5" aria-labelledby="enterprise-title">
    <EverHavenManagementHeader title-id="enterprise-title" :title="t('navigation.enterprise')" />
    <p v-if="query.isPending.value" role="status">{{ t('common.loading') }}</p>
    <p v-else-if="query.isError.value" role="alert">{{ requestFeedback(query.error.value) }}</p>
    <form
      v-else
      class="grid gap-4 rounded-lg border bg-card p-5"
      @submit.prevent="form.handleSubmit"
    >
      <p v-if="!query.data.value?.name" class="text-muted-foreground">
        {{ query.data.value?.displayName }}
      </p>
      <EverHavenFormField
        v-for="field in fields"
        :id="'enterprise-' + field"
        :key="field"
        :label="t('system.enterprise.' + field)"
        :required="field === 'name'"
      >
        <EverHavenInput
          :id="'enterprise-' + field"
          :model-value="draft[field]"
          :readonly="!writeAllowed"
          :maxlength="field === 'name' ? 160 : 80"
          @update:model-value="form.setFieldValue(field, $event)"
        />
      </EverHavenFormField>
      <p v-if="message" role="alert">{{ message }}</p>
      <div v-if="writeAllowed" class="flex gap-2">
        <EverHavenButton
          type="submit"
          :disabled="!draft.name.trim() || !dirty || blocked || pending"
          >{{ t('common.save') }}</EverHavenButton
        >
        <EverHavenButton v-if="blocked" variant="outline" @click="acknowledgeLatest">{{
          t('ux.write.readLatest')
        }}</EverHavenButton>
      </div>
    </form>
    <EverHavenSuccessToast v-if="success" :message="success" />
  </section>
</template>
