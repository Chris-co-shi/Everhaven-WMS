<script setup lang="ts">
import EverHavenLoading from '../EverHavenLoading.vue'
import './everhaven-management.css'

defineProps<{ loading: boolean; loadingText: string }>()
</script>

<template>
  <div class="everhaven-list-surface" :aria-busy="loading">
    <div v-if="$slots.toolbar" class="everhaven-list-surface__toolbar"><slot name="toolbar" /></div>
    <div class="everhaven-list-surface__body">
      <slot />
      <EverHavenLoading :model-value="loading" :text="loadingText" />
    </div>
    <slot name="footer" />
  </div>
</template>
