<script setup lang="ts">
import { useLocale } from '@/shared/i18n'

const { t } = useLocale()
</script>

<template>
  <section aria-labelledby="system-title">
    <h1 id="system-title" class="mb-2 text-page-title font-semibold tracking-tight">
      {{ t('navigation.no-entry') }}
    </h1>
    <p class="mb-6 text-muted-foreground" role="status">{{ t('navigation.no-entry-detail') }}</p>
  </section>
</template>
