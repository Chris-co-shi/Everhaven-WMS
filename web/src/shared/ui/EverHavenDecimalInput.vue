<script setup lang="ts">
import { computed, ref } from 'vue'
import { useLocale } from '@/shared/i18n'
import { formatDecimal } from '@/shared/preferences'
import EverHavenInput from './EverHavenInput.vue'
import { decimalSymbols, validDecimal, type DecimalRules } from './decimal'

defineOptions({ inheritAttrs: false })
const props = defineProps<
  DecimalRules & { id?: string; disabled?: boolean; readonly?: boolean; error?: string }
>()
const value = defineModel<string>({ required: true })
const { locale, t } = useLocale()
const symbols = computed(() => decimalSymbols(locale.value))
const inputLocale = ref<string>()
const raw = ref('')
const touched = ref(false)
const invalid = computed(() => !validDecimal(value.value, props))
const errorText = computed(
  () => props.error || (touched.value && invalid.value ? t('system.common.invalidDecimal') : ''),
)
const display = computed(() => (inputLocale.value ? raw.value : formatDecimal(value.value)))

function focus() {
  inputLocale.value = locale.value
  raw.value = symbols.value.edit(value.value)
}

function update(text: string) {
  raw.value = text
  value.value = (
    inputLocale.value === locale.value
      ? symbols.value
      : decimalSymbols(inputLocale.value ?? locale.value)
  ).parse(text)
}

function blur() {
  touched.value = true
  inputLocale.value = undefined
}
</script>

<template>
  <div>
    <EverHavenInput
      v-bind="$attrs"
      :id="id"
      inputmode="decimal"
      :model-value="display"
      :aria-invalid="invalid || !!error || undefined"
      :aria-errormessage="errorText && id ? id + '-decimal-error' : undefined"
      :disabled="disabled"
      :readonly="readonly"
      :required="required"
      @focus="focus"
      @update:model-value="update"
      @blur="blur"
    />
    <p
      v-if="errorText"
      :id="id ? id + '-decimal-error' : undefined"
      class="text-sm text-destructive"
      role="alert"
    >
      {{ errorText }}
    </p>
  </div>
</template>
