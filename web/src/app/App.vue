<script setup lang="ts">
import { computed, watchEffect } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import { useAuthSessionStore } from '@/shared/auth'
import { restoreSession } from '@/shared/api'
import { emergencyLocale, emergencyMessages, useLocale } from '@/shared/i18n'
import { EverHavenButton } from '@/shared/ui'

import { retryRuntime, runtimeState } from './runtime'

const emergency = computed(() => emergencyMessages[emergencyLocale()])
const session = useAuthSessionStore()
const route = useRoute()
const router = useRouter()
const { t, switchingError } = useLocale()
const allowed = computed(() => !route.meta.permission || session.can(route.meta.permission))
const showSignIn = computed(
  () =>
    session.status === 'anonymous' ||
    session.status === 'expired' ||
    session.status === 'unavailable',
)

watchEffect(() => {
  if (route.name === 'sign-in' && session.status === 'ready') {
    const target = route.query.to
    const name =
      typeof target === 'string' &&
      router.hasRoute(target) &&
      router.resolve({ name: target }).meta.menu
        ? target
        : 'system'
    void router.replace({ name })
    return
  }

  if (
    route.matched.length &&
    !route.meta.public &&
    (session.status === 'expired' || session.status === 'anonymous')
  ) {
    void router.replace({
      name: 'sign-in',
      query: route.meta.menu ? { to: String(route.name) } : {},
    })
  }
})
</script>

<template>
  <main v-if="runtimeState !== 'ready'" class="mx-auto max-w-lg p-8" aria-live="polite">
    <p v-if="runtimeState === 'loading'">{{ emergency.loading }}</p>
    <template v-else>
      <p role="alert">
        {{
          runtimeState === 'preferences-error' ? emergency.preferencesFailed : emergency.unavailable
        }}
      </p>
      <EverHavenButton variant="outline" @click="retryRuntime">{{
        emergency.retry
      }}</EverHavenButton>
    </template>
  </main>
  <p v-if="switchingError && runtimeState === 'ready'" class="m-3" role="alert">
    {{ switchingError }}
  </p>
  <RouterView
    v-if="
      runtimeState === 'ready' &&
      (route.meta.public ? showSignIn : session.status === 'ready' && allowed)
    "
    :key="route.meta.public ? 'public' : session.generation"
  />
  <main v-else-if="runtimeState === 'ready'" class="mx-auto max-w-lg p-8" aria-live="polite">
    <template v-if="session.status === 'unavailable'">
      <p role="alert">{{ t('common.requestFailed') }}</p>
      <EverHavenButton v-if="session.getSession()" variant="outline" @click="restoreSession">{{
        t('system.common.retry')
      }}</EverHavenButton>
      <RouterLink :to="{ name: 'sign-in' }" class="m-3 text-primary underline">{{
        t('navigation.signIn')
      }}</RouterLink>
    </template>
    <template v-else-if="session.status === 'ready' && !route.meta.public">
      <p role="alert">{{ t('common.forbidden') }}</p>
      <RouterLink :to="{ name: 'system' }" class="text-primary underline">{{
        t('navigation.system')
      }}</RouterLink>
    </template>
    <p v-else>{{ t('common.loading') }}</p>
  </main>
</template>
