<script setup lang="ts">
import { computed } from 'vue'
import { useLocale } from '../i18n/locale'
import EverHavenDecimalInput from './EverHavenDecimalInput.vue'
import { validDecimal, type DecimalDraft } from './decimal'

/** 合法数量按 Decimal String 传递；非法草稿须在提交前拒绝，单位换算由业务层决定。 */
export interface QuantityUnit {
  value: string
  label: string
}
const props = withDefaults(
  defineProps<{
    modelValue: DecimalDraft
    unitValue: string
    units: readonly QuantityUnit[]
    label: string
    unitLabel?: string
    disabled?: boolean
    unitDisabled?: boolean
    readonly?: boolean
    required?: boolean
    precision?: number
    min?: string
    max?: string
    error?: string
  }>(),
  {},
)
const emit = defineEmits<{
  'update:modelValue': [value: DecimalDraft]
  'update:unitValue': [value: string]
}>()
const { tForOwner } = useLocale()
const unitName = computed(() => props.unitLabel ?? tForOwner('system', 'system.common.unit'))
const invalidUnit = computed(
  () => !!props.unitValue && !props.units.some((item) => item.value === props.unitValue),
)
const invalidQuantity = computed(() => !validDecimal(props.modelValue, props))
function updateUnit(event: Event): void {
  const value = (event.target as HTMLSelectElement).value
  if (!props.disabled && !props.unitDisabled && props.units.some((item) => item.value === value))
    emit('update:unitValue', value)
}
</script>

<template>
  <div
    class="everhaven-quantity-input"
    :class="{
      'everhaven-quantity-input--invalid': !!error || invalidUnit || invalidQuantity,
      'everhaven-quantity-input--disabled': disabled,
    }"
  >
    <EverHavenDecimalInput
      :aria-label="label"
      :model-value="modelValue"
      :disabled="disabled"
      :readonly="readonly"
      :required="required"
      :precision="precision"
      :min="min"
      :max="max"
      @update:model-value="emit('update:modelValue', $event)"
    />
    <select
      class="everhaven-quantity-input__unit"
      :aria-label="unitName"
      :value="unitValue"
      :disabled="disabled || unitDisabled || readonly"
      :aria-invalid="invalidUnit"
      @change="updateUnit"
    >
      <option v-for="unit in units" :key="unit.value" :value="unit.value">{{ unit.label }}</option>
    </select>
    <p v-if="error || invalidUnit" class="everhaven-quantity-input__error" role="alert">
      {{ error || tForOwner('system', 'system.common.invalidQuantity') }}
    </p>
  </div>
</template>
