<script setup lang="ts">
import { Search } from '@lucide/vue'
import EverHavenInput from '../EverHavenInput.vue'
import './everhaven-management.css'

defineProps<{ label: string }>()
const model = defineModel<string>({ required: true })
</script>

<template>
  <label class="everhaven-crud-search">
    <Search :size="17" aria-hidden="true" />
    <span class="sr-only">{{ label }}</span>
    <EverHavenInput v-model="model" type="search" :placeholder="label" />
  </label>
</template>
