<script setup lang="ts">
import { RouterLink } from 'vue-router'
import { useLocale } from '@/core/i18n/locale'

const { t } = useLocale()
</script>

<template>
  <section aria-labelledby="system-title">
    <h1 id="system-title" class="mb-2 text-page-title font-semibold tracking-tight">
      {{ t('navigation.system') }}
    </h1>
    <p class="mb-6 text-muted-foreground">{{ t('system.description') }}</p>
    <div class="grid gap-3 rounded-surface border border-border bg-surface p-6 shadow-sm">
      <RouterLink :to="{ name: 'languages' }" class="text-primary underline">{{
        t('navigation.languages')
      }}</RouterLink>
      <RouterLink :to="{ name: 'messages' }" class="text-primary underline">{{
        t('navigation.messages')
      }}</RouterLink>
    </div>
  </section>
</template>
