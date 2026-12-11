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
  disabled?: boolean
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
// Reka 登记的选项文本在语言切换时可能未刷新，触发器读取当前选项标签。
const selectedLabel = computed(
  () =>
    props.options.find((option) => (String(option.value) || emptyValue) === selected.value)
      ?.label ?? props.placeholder,
)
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
    <EverHavenSelectTrigger :aria-label="placeholder" v-bind="$attrs">
      <EverHavenSelectValue :placeholder="placeholder">{{ selectedLabel }}</EverHavenSelectValue>
    </EverHavenSelectTrigger>
    <EverHavenSelectContent class="everhaven-ui-select__content" position="popper" :side-offset="5">
      <EverHavenSelectItem
        v-for="option in options"
        :key="String(option.value)"
        class="everhaven-ui-select__item"
        :value="String(option.value) || emptyValue"
        :disabled="option.disabled"
      >
        {{ option.label }}
      </EverHavenSelectItem>
    </EverHavenSelectContent>
  </EverHavenSelectPrimitive>
</template>
