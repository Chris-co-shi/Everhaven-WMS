<script setup lang="ts">
import { ChevronLeft, ChevronRight } from '@lucide/vue'
import EverHavenButton from '../EverHavenButton.vue'
import './everhaven-management.css'

defineProps<{ pages: number; summary: string; previousLabel: string; nextLabel: string }>()
const page = defineModel<number>({ required: true })
</script>

<template>
  <nav class="everhaven-crud-pagination" :aria-label="summary">
    <EverHavenButton
      variant="outline"
      size="icon"
      :aria-label="previousLabel"
      :disabled="page <= 1"
      @click="page--"
    >
      <ChevronLeft :size="16" aria-hidden="true" />
    </EverHavenButton>
    <span>{{ summary }}</span>
    <EverHavenButton
      variant="outline"
      size="icon"
      :aria-label="nextLabel"
      :disabled="page >= pages"
      @click="page++"
    >
      <ChevronRight :size="16" aria-hidden="true" />
    </EverHavenButton>
  </nav>
</template>
