<script setup lang="ts">
import { useForm } from '@tanstack/vue-form'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { ref, watch } from 'vue'
import {
  ApiError,
  apiRequest,
  formFeedback,
  needsReload,
  requestFeedback,
  signOut,
} from '@/shared/api'
import { useLocale } from '@/shared/i18n'
import { EverHavenButton, EverHavenFormField, EverHavenInput, submitWithFocus } from '@/shared/ui'
import { EverHavenManagementHeader, EverHavenSuccessToast } from '@/shared/ui/management'

const { t } = useLocale()
const client = useQueryClient()
const queryKey = ['personal-account']
const profile = useQuery({
  queryKey,
  queryFn: ({ signal }) => apiRequest('get', '/auth/me/account', { signal }),
})
const error = ref('')
const emailError = ref('')
const passwordError = ref('')
const passwordFields = ['currentPassword', 'newPassword', 'confirmation'] as const
const fieldErrors = ref<Partial<Record<(typeof passwordFields)[number], string>>>({})
const success = ref('')
const profileBlocked = ref(false)
const passwordBlocked = ref(false)

const contactForm = useForm({
  defaultValues: { email: '' },
  onSubmit: async ({ value }) => {
    const current = profile.data.value
    if (!current || profileBlocked.value) return
    error.value = ''
    success.value = ''
    emailError.value = ''
    try {
      const updated = await apiRequest('patch', '/auth/me/account', {
        data: { version: current.version, email: value.email.trim() || null },
      })
      client.setQueryData(queryKey, updated)
      contactForm.reset({ email: updated.email ?? '' })
      success.value = t('system.account.saved')
    } catch (cause) {
      const feedback = formFeedback(cause, ['email'])
      emailError.value = feedback.fieldErrors.email ?? ''
      error.value = feedback.message
      profileBlocked.value = needsReload(cause)
    }
  },
})
const contact = contactForm.useStore((state) => state.values)
const contactPending = contactForm.useStore((state) => state.isSubmitting)

async function readContact() {
  const result = await profile.refetch()
  if (result.isSuccess && result.data) {
    if (!contactForm.state.isDirty) contactForm.reset({ email: result.data.email ?? '' })
    profileBlocked.value = false
    error.value = ''
  }
}

watch(
  profile.data,
  (value) => {
    if (value && !contactForm.state.isDirty) contactForm.reset({ email: value.email ?? '' })
  },
  { immediate: true },
)

const passwordForm = useForm({
  defaultValues: { currentPassword: '', newPassword: '', confirmation: '' },
  onSubmit: async ({ value }) => {
    if (passwordBlocked.value) return
    passwordError.value = ''
    fieldErrors.value = {}
    if (value.newPassword !== value.confirmation) {
      fieldErrors.value.confirmation = t('system.account.passwordMismatch')
      return
    }
    if ([...value.newPassword].length < 15 || [...value.newPassword].length > 128) {
      fieldErrors.value.newPassword = t('auth.login.newPasswordLength')
      return
    }
    try {
      await apiRequest('post', '/auth/me/account/password', {
        data: { currentPassword: value.currentPassword, newPassword: value.newPassword },
      })
      passwordForm.reset()
      await signOut()
    } catch (cause) {
      passwordBlocked.value = needsReload(cause)
      const code = cause instanceof ApiError ? cause.code : undefined
      const feedback = formFeedback(
        cause,
        ['currentPassword', 'newPassword'],
        code === 'AUTH_INVALID_PASSWORD_LENGTH'
          ? 'newPassword'
          : code === 'AUTH_INCORRECT_CURRENT_PASSWORD'
            ? 'currentPassword'
            : undefined,
      )
      fieldErrors.value = feedback.fieldErrors
      passwordError.value = feedback.message
    }
  },
})
const password = passwordForm.useStore((state) => state.values)
const passwordPending = passwordForm.useStore((state) => state.isSubmitting)
function updateEmail(value: string) {
  emailError.value = ''
  contactForm.setFieldValue('email', value)
}

function updatePassword(field: (typeof passwordFields)[number], value: string) {
  delete fieldErrors.value[field]
  if (field === 'newPassword') delete fieldErrors.value.confirmation
  passwordForm.setFieldValue(field, value)
}
</script>

<template>
  <section class="mx-auto grid w-full max-w-3xl gap-5" aria-labelledby="personal-account-title">
    <EverHavenManagementHeader title-id="personal-account-title" :title="t('navigation.account')" />
    <p v-if="profile.isPending.value" role="status">{{ t('common.loading') }}</p>
    <div v-else-if="profile.isError.value" role="alert">
      <p>{{ requestFeedback(profile.error.value) }}</p>
      <EverHavenButton variant="outline" @click="readContact">{{
        t('common.retry')
      }}</EverHavenButton>
    </div>
    <form
      v-else-if="profile.data.value"
      class="grid gap-4 rounded-lg border bg-card p-5"
      @submit.prevent="submitWithFocus($event, contactForm.handleSubmit)"
    >
      <dl class="grid gap-3 sm:grid-cols-3">
        <div>
          <dt>{{ t('auth.username') }}</dt>
          <dd>{{ profile.data.value.username }}</dd>
        </div>
        <div>
          <dt>{{ t('system.account.displayName') }}</dt>
          <dd>{{ profile.data.value.displayName }}</dd>
        </div>
        <div>
          <dt>{{ t('system.account.employeeNumber') }}</dt>
          <dd>{{ profile.data.value.employeeNumber || '—' }}</dd>
        </div>
      </dl>
      <EverHavenFormField
        id="personal-email"
        :label="t('system.account.email')"
        :error="emailError"
        v-slot="{ id, invalid, describedBy }"
      >
        <EverHavenInput
          :id="id"
          :aria-invalid="invalid"
          :aria-describedby="describedBy"
          type="email"
          autocomplete="email"
          :maxlength="254"
          :model-value="contact.email"
          @update:model-value="updateEmail"
        />
      </EverHavenFormField>
      <p v-if="error" role="alert" tabindex="-1" class="text-destructive">{{ error }}</p>
      <div>
        <EverHavenButton
          type="submit"
          :disabled="
            contactPending || profileBlocked || contact.email === (profile.data.value.email ?? '')
          "
        >
          {{ t('common.save') }}
        </EverHavenButton>
        <EverHavenButton v-if="profileBlocked" variant="outline" @click="readContact">{{
          t('ux.write.readLatest')
        }}</EverHavenButton>
      </div>
    </form>
    <form
      class="grid gap-4 rounded-lg border bg-card p-5"
      @submit.prevent="submitWithFocus($event, passwordForm.handleSubmit)"
    >
      <h2 class="text-lg font-semibold">{{ t('system.account.changePassword') }}</h2>
      <p class="text-muted-foreground">{{ t('system.account.changePasswordImpact') }}</p>
      <EverHavenFormField
        v-for="field in passwordFields"
        :id="'personal-' + field"
        :key="field"
        required
        :label="t('system.account.' + field)"
        :error="fieldErrors[field]"
        v-slot="{ id, invalid, describedBy }"
      >
        <EverHavenInput
          :id="id"
          :aria-invalid="invalid"
          :aria-describedby="describedBy"
          type="password"
          :autocomplete="field === 'currentPassword' ? 'current-password' : 'new-password'"
          :model-value="password[field]"
          @update:model-value="updatePassword(field, $event)"
        />
      </EverHavenFormField>
      <p v-if="passwordError" role="alert" tabindex="-1" class="text-destructive">
        {{ passwordError }}
      </p>
      <div>
        <EverHavenButton
          type="submit"
          :disabled="
            passwordPending || passwordBlocked || passwordFields.some((field) => !password[field])
          "
        >
          {{ t('system.account.changePassword') }}
        </EverHavenButton>
        <EverHavenButton v-if="passwordBlocked" variant="outline" @click="signOut">{{
          t('auth.signOut')
        }}</EverHavenButton>
      </div>
    </form>
    <EverHavenSuccessToast v-if="success" :message="success" />
  </section>
</template>
