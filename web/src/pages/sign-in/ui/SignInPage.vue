<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthSessionStore } from '@/shared/auth'
import { useLocale } from '@/shared/i18n'
import { completePassword, requestFeedback, signIn } from '@/shared/api'
import { EverHavenButton, EverHavenInput, submitWithFocus } from '@/shared/ui'
import './auth-entry.css'

const { t } = useLocale()
const session = useAuthSessionStore()
const route = useRoute()
const router = useRouter()
const form = reactive({ username: '', password: '', newPassword: '' })
const errors = reactive({ username: '', password: '', newPassword: '' })
const changing = ref(false)
const submitting = ref(false)
const feedback = ref('')
const notice = ref('')

function validate() {
  errors.username = !form.username.trim()
    ? t('auth.login.usernameRequired')
    : form.username.trim().length > 64
      ? t('auth.login.usernameTooLong')
      : ''
  errors.password = !form.password ? t('auth.login.passwordRequired') : ''
  const newPasswordLength = [...form.newPassword].length
  errors.newPassword =
    changing.value && (newPasswordLength < 15 || newPasswordLength > 128)
      ? t('auth.login.newPasswordLength')
      : ''
  return !errors.username && !errors.password && !errors.newPassword
}

function changeMode() {
  changing.value = !changing.value
  feedback.value = notice.value = ''
  form.password = form.newPassword = ''
  errors.username = errors.password = errors.newPassword = ''
}

async function submit() {
  if (submitting.value) return
  feedback.value = notice.value = ''
  if (!validate()) return
  submitting.value = true
  try {
    if (changing.value) {
      await completePassword(form.username, form.password, form.newPassword)
      changeMode()
      notice.value = t('auth.changed')
    } else {
      await signIn(form.username, form.password)
      form.password = ''
      const target = route.query.to
      await router.replace({
        name:
          typeof target === 'string' &&
          router.hasRoute(target) &&
          router.resolve({ name: target }).meta.menu
            ? target
            : 'system',
      })
    }
  } catch (cause) {
    feedback.value = requestFeedback(cause)
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <article class="auth-entry" aria-labelledby="auth-entry-title">
    <header class="auth-entry__header">
      <div class="auth-entry__heading">
        <h2 id="auth-entry-title">
          {{ t(changing ? 'auth.changePassword' : 'auth.login.welcome') }}
        </h2>
        <p>{{ t(changing ? 'auth.login.changeDescription' : 'auth.login.description') }}</p>
      </div>
    </header>

    <p v-if="session.logoutUnconfirmed" role="alert" class="auth-entry__error">
      {{ t('auth.logoutUnconfirmed') }}
    </p>
    <div v-if="feedback" class="auth-entry__error" role="alert">
      <span aria-hidden="true">!</span>
      <p>{{ feedback }}</p>
    </div>
    <p v-if="notice" class="auth-entry__notice" role="status">{{ notice }}</p>

    <form
      id="login-form"
      class="auth-entry__form"
      novalidate
      @submit.prevent="submitWithFocus($event, submit)"
    >
      <div class="auth-field" :class="{ 'auth-field--error': errors.username }">
        <label for="login-username">{{ t('auth.username') }}</label>
        <EverHavenInput
          id="login-username"
          v-model="form.username"
          autocomplete="username"
          name="username"
          :placeholder="t('auth.login.usernamePlaceholder')"
          :disabled="submitting"
          :aria-invalid="!!errors.username"
          :aria-describedby="errors.username ? 'login-username-error' : undefined"
          size="large"
          @input="errors.username = ''"
        />
        <span
          v-if="errors.username"
          id="login-username-error"
          class="auth-field__error"
          role="alert"
          >{{ errors.username }}</span
        >
      </div>

      <div class="auth-field" :class="{ 'auth-field--error': errors.password }">
        <div class="auth-field__label-row">
          <label for="login-password">{{
            t(changing ? 'auth.temporaryPassword' : 'auth.password')
          }}</label>
          <span>{{ t('auth.login.passwordCaseSensitive') }}</span>
        </div>
        <EverHavenInput
          id="login-password"
          v-model="form.password"
          autocomplete="current-password"
          name="password"
          type="password"
          :placeholder="t('auth.login.passwordPlaceholder')"
          :disabled="submitting"
          :aria-invalid="!!errors.password"
          :aria-describedby="errors.password ? 'login-password-error' : undefined"
          size="large"
          @input="errors.password = ''"
        />
        <span
          v-if="errors.password"
          id="login-password-error"
          class="auth-field__error"
          role="alert"
          >{{ errors.password }}</span
        >
      </div>

      <div v-if="changing" class="auth-field" :class="{ 'auth-field--error': errors.newPassword }">
        <label for="login-new-password">{{ t('auth.newPassword') }}</label>
        <EverHavenInput
          id="login-new-password"
          v-model="form.newPassword"
          autocomplete="new-password"
          name="newPassword"
          type="password"
          :disabled="submitting"
          :aria-invalid="!!errors.newPassword"
          :aria-describedby="
            errors.newPassword ? 'login-new-password-error' : 'login-new-password-hint'
          "
          size="large"
          @input="errors.newPassword = ''"
        />
        <span
          v-if="errors.newPassword"
          id="login-new-password-error"
          class="auth-field__error"
          role="alert"
          >{{ errors.newPassword }}</span
        >
        <span v-else id="login-new-password-hint" class="text-muted-foreground">{{
          t('auth.login.newPasswordLength')
        }}</span>
      </div>

      <EverHavenButton
        class="auth-entry__submit"
        theme="primary"
        type="submit"
        size="large"
        block
        :loading="submitting"
      >
        {{ t(changing ? 'auth.changePassword' : 'navigation.signIn') }}
      </EverHavenButton>
      <EverHavenButton
        class="auth-entry__mode"
        variant="ghost"
        :disabled="submitting"
        @click="changeMode"
      >
        {{ t(changing ? 'auth.backToSignIn' : 'auth.changePassword') }}
      </EverHavenButton>
    </form>
  </article>
</template>
