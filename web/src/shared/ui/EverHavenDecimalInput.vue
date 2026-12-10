<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useLocale } from '@/shared/i18n'
import { formatDecimal } from '@/shared/preferences'
import EverHavenInput from './EverHavenInput.vue'
import { decimalSymbols, validDecimal, type DecimalDraft, type DecimalRules } from './decimal'

defineOptions({ inheritAttrs: false })
const props = defineProps<
  DecimalRules & { id?: string; disabled?: boolean; readonly?: boolean; error?: string }
>()
const value = defineModel<DecimalDraft>({ required: true })
const { locale, t } = useLocale()
const symbols = computed(() => decimalSymbols(locale.value))
const inputLocale = ref<string>()
const raw = ref('')
const touched = ref(false)
const invalid = computed(() => !validDecimal(value.value, props))
const errorText = computed(
  () => props.error || (touched.value && invalid.value ? t('system.common.invalidDecimal') : ''),
)
const display = computed(() => {
  if (inputLocale.value) return raw.value
  return typeof value.value === 'string' ? formatDecimal(value.value) : value.value.raw
})
let lastInput: DecimalDraft | undefined

function focus() {
  const draft = value.value
  inputLocale.value = typeof draft === 'string' ? locale.value : draft.locale
  raw.value = typeof draft === 'string' ? symbols.value.edit(draft) : draft.raw
}

watch(value, (draft) => {
  // 表单重置或外部回填应覆盖旧草稿；本次输入的回传不重新格式化光标位置。
  if (!inputLocale.value || draft === lastInput) return
  inputLocale.value = typeof draft === 'string' ? locale.value : draft.locale
  raw.value = typeof draft === 'string' ? symbols.value.edit(draft) : draft.raw
  touched.value = false
})

function update(text: string) {
  raw.value = text
  lastInput = (
    inputLocale.value === locale.value
      ? symbols.value
      : decimalSymbols(inputLocale.value ?? locale.value)
  ).parse(text)
  value.value = lastInput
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
