<script setup lang="ts">
import { computed } from 'vue'
import {
  EverHavenSelectPrimitive,
  EverHavenSelectContent,
  EverHavenSelectItem,
  EverHavenSelectTrigger,
  EverHavenSelectValue,
} from './select'

interface Option {
  label: string
  value: string | number
}
defineOptions({ inheritAttrs: false })
const props = defineProps<{
  modelValue?: string | number
  options: readonly Option[]
  placeholder?: string
  disabled?: boolean
}>()
const emit = defineEmits<{
  'update:modelValue': [value: string]
  change: [value: { value: string }]
}>()
const emptyValue = '__mom_select_empty__'
const selected = computed(() => String(props.modelValue ?? '') || emptyValue)
function change(value: unknown): void {
  const next = String(value ?? '') === emptyValue ? '' : String(value ?? '')
  emit('update:modelValue', next)
  emit('change', { value: next })
}
</script>

<template>
  <EverHavenSelectPrimitive
    :model-value="selected"
    :disabled="disabled"
    @update:model-value="change"
  >
    <EverHavenSelectTrigger class="everhaven-ui-select" :aria-label="placeholder" v-bind="$attrs"
      ><EverHavenSelectValue :placeholder="placeholder"
    /></EverHavenSelectTrigger>
    <EverHavenSelectContent class="everhaven-ui-select__content" position="popper" :side-offset="5">
      <EverHavenSelectItem
        v-for="option in options"
        :key="String(option.value)"
        class="everhaven-ui-select__item"
        :value="String(option.value) || emptyValue"
      >
        {{ option.label }}
      </EverHavenSelectItem>
    </EverHavenSelectContent>
  </EverHavenSelectPrimitive>
</template>
