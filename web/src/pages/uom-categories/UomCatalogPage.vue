<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthSessionStore } from '@/shared/auth'
import { useLocale } from '@/shared/i18n'
import { EverHavenButton } from '@/shared/ui'
import { EverHavenManagementHeader } from '@/shared/ui/management'
import UomCategoriesPage from './UomCategoriesPage.vue'
import UomUnits from './UomUnits.vue'

const { t } = useLocale()
const session = useAuthSessionStore()
const router = useRouter()
const tab = ref<'categories' | 'units'>(
  session.can('masterdata:units:read') ? 'units' : 'categories',
)
watch(
  () => session.authorizationRevision,
  () => {
    if (!session.can('page:masterdata:units')) void router.replace({ name: 'home' })
  },
)
</script>

<template>
  <section class="grid gap-4">
    <EverHavenManagementHeader title-id="uom-catalog-title" :title="t('masterdata.uom.catalog')" />
    <nav class="flex gap-2" :aria-labelledby="'uom-catalog-title'">
      <EverHavenButton
        v-for="name in ['categories', 'units'] as const"
        :key="name"
        :variant="tab === name ? 'default' : 'outline'"
        :aria-pressed="tab === name"
        @click="tab = name"
        >{{ t('masterdata.uom.' + name) }}</EverHavenButton
      >
    </nav>
    <template v-if="tab === 'categories'">
      <UomCategoriesPage
        v-if="session.can('masterdata:uom-categories:read')"
        :key="session.authorizationRevision"
      />
      <p v-else role="status">{{ t('masterdata.uom.no_read') }}</p>
    </template>
    <template v-else>
      <UomUnits v-if="session.can('masterdata:units:read')" :key="session.authorizationRevision" />
      <p v-else role="status">{{ t('masterdata.uom.no_read') }}</p>
    </template>
  </section>
</template>
