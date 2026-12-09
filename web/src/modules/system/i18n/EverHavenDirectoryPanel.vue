<script setup lang="ts">
import { useId } from 'vue'
import { useLocale } from '@/core/i18n/locale'
import { EverHavenButton } from '@/core/ui'
import EverHavenManagementHeader from '@/core/ui/management/EverHavenManagementHeader.vue'
import EverHavenListSurface from '@/core/ui/management/EverHavenListSurface.vue'
import EverHavenCrudSearch from '@/core/ui/management/EverHavenCrudSearch.vue'
import EverHavenCrudPagination from '@/core/ui/management/EverHavenCrudPagination.vue'

defineProps<{
  title: string
  loading: boolean
  error: string
  empty: boolean
  pages: number
  busy?: boolean
}>()
const emit = defineEmits<{ refresh: []; create: [event: MouseEvent] }>()
const search = defineModel<string>('search', { required: true })
const page = defineModel<number>('page', { required: true })
const titleId = useId()
const { t } = useLocale()
</script>

<template>
  <section :aria-labelledby="titleId">
    <EverHavenManagementHeader :title-id="titleId" :title="title">
      <template #actions>
        <EverHavenButton variant="outline" :disabled="loading || busy" @click="emit('refresh')">
          {{ t('common.refresh') }}
        </EverHavenButton>
        <EverHavenButton :disabled="loading || busy" @click="emit('create', $event)">
          {{ t('common.create') }}
        </EverHavenButton>
      </template>
    </EverHavenManagementHeader>
    <EverHavenListSurface :loading="loading" :loading-text="t('common.loading')">
      <template #toolbar>
        <EverHavenCrudSearch v-model="search" :label="t('common.search')" />
      </template>
      <p v-if="error" role="alert" class="p-4 text-destructive">{{ error }}</p>
      <p v-else-if="empty && !loading" class="p-4 text-muted-foreground">
        {{ t(search.trim() ? 'common.noMatches' : 'common.empty') }}
      </p>
      <slot v-else-if="!empty" />
      <template #footer>
        <EverHavenCrudPagination
          v-if="!error && !loading && pages > 1"
          v-model="page"
          :pages="pages"
          :summary="t('common.page', [page, pages])"
          :previous-label="t('common.previous')"
          :next-label="t('common.next')"
        />
      </template>
    </EverHavenListSurface>
  </section>
</template>
