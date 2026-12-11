<script setup lang="ts">
import { Search, X } from '@lucide/vue'
import { useLocale } from '@/shared/i18n'
import EverHavenButton from '../EverHavenButton.vue'
import EverHavenInput from '../EverHavenInput.vue'
import './everhaven-management.css'

defineProps<{ label: string }>()
const { t } = useLocale()
const model = defineModel<string>({ required: true })
</script>

<template>
  <div class="flex items-center gap-1">
    <label class="everhaven-crud-search">
      <Search :size="17" aria-hidden="true" />
      <span class="sr-only">{{ label }}</span>
      <EverHavenInput v-model="model" type="search" :placeholder="label" />
    </label>
    <EverHavenButton
      variant="ghost"
      size="icon"
      :aria-label="t('ux.list.clearQuery')"
      :title="t('ux.list.clearQuery')"
      :disabled="!model"
      @click="model = ''"
    >
      <X :size="16" aria-hidden="true" />
    </EverHavenButton>
  </div>
</template>
