<script setup lang="ts">
import { RouterLink } from 'vue-router'
import { useLocale } from '@/shared/i18n'

const { t } = useLocale()
</script>

<template>
  <section aria-labelledby="not-found-title">
    <h1 id="not-found-title" class="text-page-title font-semibold">
      {{ t('navigation.notFound') }}
    </h1>
    <RouterLink :to="{ name: 'system' }" class="mt-4 inline-block text-primary underline">{{
      t('navigation.system')
    }}</RouterLink>
  </section>
</template>
