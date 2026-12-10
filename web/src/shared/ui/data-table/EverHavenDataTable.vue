<script setup lang="ts">
import { useLocale } from '@/shared/i18n'
import { EverHavenCrudPagination, EverHavenListSurface } from '../management'
import EverHavenButton from '../EverHavenButton.vue'

defineProps<{
  pages: number
  loading: boolean
  empty: boolean
  error?: string
  filtered?: boolean
}>()
const page = defineModel<number>({ required: true })
defineEmits<{ retry: [] }>()
const { t } = useLocale()
</script>

<template>
  <EverHavenListSurface
    class="everhaven-data-table"
    :loading="loading"
    :loading-text="t('common.loading')"
  >
    <template #toolbar><slot name="toolbar" /></template>
    <slot />
    <p v-if="error" class="flex flex-wrap items-center gap-2 p-4 text-destructive" role="alert">
      {{ error }}
      <EverHavenButton variant="outline" @click="$emit('retry')">{{
        t('common.reload')
      }}</EverHavenButton>
    </p>
    <p v-else-if="empty && !loading" class="p-4 text-muted-foreground" role="status">
      {{ t(filtered ? 'common.noMatches' : 'common.empty') }}
    </p>
    <template #footer>
      <EverHavenCrudPagination
        v-model="page"
        :pages="pages"
        :summary="t('common.page', [page, pages])"
        :previous-label="t('common.previous')"
        :next-label="t('common.next')"
      />
    </template>
  </EverHavenListSurface>
</template>
