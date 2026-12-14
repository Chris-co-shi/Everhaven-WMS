<script setup lang="ts">
import { useId } from 'vue'
import { useLocale } from '@/shared/i18n'
import { EverHavenDataTable } from '@/shared/ui/data-table'
import { EverHavenButton } from '@/shared/ui'
import {
  EverHavenCrudSearch,
  EverHavenListFilters,
  EverHavenManagementHeader,
} from '@/shared/ui/management'

defineProps<{
  title: string
  loading: boolean
  error: string
  empty: boolean
  filtered: boolean
  pages: number
  total?: number
  busy?: boolean
  canCreate: boolean
  searchLabel?: string
  canReset?: boolean
}>()
const emit = defineEmits<{ refresh: []; reset: []; create: [event: MouseEvent] }>()
const search = defineModel<string>('search', { required: true })
const page = defineModel<number>('page', { required: true })
const titleId = useId()
const { t } = useLocale()
</script>

<template>
  <section :aria-labelledby="titleId">
    <EverHavenManagementHeader :title-id="titleId" :title="title">
      <template #actions>
        <EverHavenButton
          v-if="canCreate"
          :disabled="loading || busy"
          @click="emit('create', $event)"
        >
          {{ t('common.create') }}
        </EverHavenButton>
      </template>
    </EverHavenManagementHeader>
    <EverHavenDataTable
      v-model="page"
      :loading="loading"
      :error="error"
      :empty="empty"
      :filtered="filtered"
      :pages="pages"
      :total="total"
      @retry="emit('refresh')"
    >
      <template #toolbar>
        <EverHavenListFilters :changed="!!canReset" @reset="emit('reset')">
          <EverHavenCrudSearch v-model="search" :label="searchLabel ?? t('common.search')" />
          <slot name="filters" />
          <template #actions>
            <EverHavenButton
              class="ml-auto"
              variant="outline"
              :disabled="loading"
              @click="emit('refresh')"
            >
              {{ t('common.refresh') }}
            </EverHavenButton>
          </template>
        </EverHavenListFilters>
      </template>
      <slot v-if="!error && !empty" />
    </EverHavenDataTable>
  </section>
</template>
