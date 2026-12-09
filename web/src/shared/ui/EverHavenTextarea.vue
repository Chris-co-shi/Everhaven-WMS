<script setup lang="ts">
import { EverHavenTextareaPrimitive } from './textarea'
defineProps<{ modelValue?: string; disabled?: boolean; maxlength?: number }>()
const emit = defineEmits<{ 'update:modelValue': [value: string] }>()
</script>

<template>
  <EverHavenTextareaPrimitive
    class="everhaven-ui-input everhaven-ui-textarea"
    :model-value="modelValue ?? ''"
    :disabled="disabled"
    :maxlength="maxlength"
    @update:model-value="emit('update:modelValue', String($event))"
  />
</template>
