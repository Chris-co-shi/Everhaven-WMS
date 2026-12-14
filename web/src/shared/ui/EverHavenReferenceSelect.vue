<script setup lang="ts">
import { computed, onScopeDispose, ref, watch } from 'vue'
import { ChevronDown } from '@lucide/vue'
import {
  ComboboxAnchor,
  ComboboxContent,
  ComboboxInput,
  ComboboxItem,
  ComboboxPortal,
  ComboboxRoot,
  ComboboxTrigger,
} from 'reka-ui'
import { useLocale } from '../i18n/locale'

/** 业务对象只读摘要；组件只负责交互，不持有任何领域 API。 */
export interface ReferenceOption {
  id: string
  code: string
  name: string
  detail?: string
}
export interface ReferencePage {
  records: ReferenceOption[]
  totalPages: number
}
const props = withDefaults(
  defineProps<{
    modelValue: string
    label: string
    search: (keyword: string, page: number, signal: AbortSignal) => Promise<ReferencePage>
    resolve: (id: string, signal: AbortSignal) => Promise<ReferenceOption>
    parentKey?: string
    scopeKey?: string | number
    disabled?: boolean
    placeholder?: string
    searchPlaceholder?: string
    emptyText?: string
    loadingText?: string
    errorText?: string
    retryText?: string
    moreText?: string
    clearText?: string
  }>(),
  { parentKey: '', placeholder: '' },
)
const emit = defineEmits<{
  'update:modelValue': [value: string]
  selection: [option: ReferenceOption | undefined]
}>()
const { tForOwner } = useLocale()
const uiText = (value: string | undefined, key: string) => value ?? tForOwner('system', key)
const options = ref<ReferenceOption[]>([]),
  selected = ref<ReferenceOption>()
const keyword = ref(''),
  page = ref(0),
  totalPages = ref(1),
  open = ref(false)
const loading = ref(false),
  error = ref(false),
  resolving = ref(false),
  resolveError = ref(false)
let listController: AbortController | undefined, detailController: AbortController | undefined
let debounce: ReturnType<typeof setTimeout> | undefined
let failedPage = 1
const more = Object.freeze({})
let listSequence = 0,
  detailSequence = 0
const hasMore = computed(() => page.value < totalPages.value)
function displayValue(value: unknown): string {
  if (!value) return ''
  const option = options.value.find((item) => item.id === value) ?? selected.value
  return option?.id === value ? `${option.name} · ${option.code}` : ''
}
async function load(nextPage = 1): Promise<void> {
  if (props.disabled) return
  const current = ++listSequence
  listController?.abort()
  const controller = new AbortController()
  listController = controller
  loading.value = true
  error.value = false
  try {
    const result = await props.search(keyword.value.trim(), nextPage, controller.signal)
    if (current !== listSequence || controller.signal.aborted) return
    const existing = new Set(options.value.map((option) => option.id))
    options.value =
      nextPage === 1
        ? result.records
        : [...options.value, ...result.records.filter((option) => !existing.has(option.id))]
    page.value = nextPage
    totalPages.value = result.totalPages
  } catch {
    if (current === listSequence && !controller.signal.aborted) {
      failedPage = nextPage
      error.value = true
    }
  } finally {
    if (current === listSequence) loading.value = false
  }
}
function cancelResolve() {
  ++detailSequence
  detailController?.abort()
  resolveError.value = false
  resolving.value = false
}

async function resolveSelected(id: string): Promise<void> {
  cancelResolve()
  const current = detailSequence
  if (!id) {
    selected.value = undefined
    emit('selection', undefined)
    return
  }
  selected.value = undefined
  emit('selection', undefined)
  const controller = new AbortController()
  detailController = controller
  resolving.value = true
  try {
    const option = await props.resolve(id, controller.signal)
    if (current === detailSequence && !controller.signal.aborted) {
      if (option.id !== id) throw new Error('Reference ID mismatch')
      selected.value = option
      emit('selection', option)
    }
  } catch {
    if (current === detailSequence && !controller.signal.aborted) {
      selected.value = undefined
      resolveError.value = true
    }
  } finally {
    if (current === detailSequence) resolving.value = false
  }
}
function resetSearch() {
  clearTimeout(debounce)
  listController?.abort()
  ++listSequence
  loading.value = false
  error.value = false
  options.value = []
  page.value = 0
  totalPages.value = 1
}

function onSearch(value: string): void {
  if (props.disabled) return
  resetSearch()
  keyword.value = value
  open.value = true
  loading.value = true
  debounce = setTimeout(() => void load(), 250)
}

function toggleOpen(value: boolean) {
  if (props.disabled) value = false
  open.value = value
  if (!value) {
    resetSearch()
    keyword.value = ''
  } else if (!page.value && !loading.value) {
    void load()
  }
}
function onInput(event: Event): void {
  if (event instanceof InputEvent && event.isComposing) return
  onSearch((event.target as HTMLInputElement).value)
}

function onSelect(option: ReferenceOption): void {
  if (props.disabled) return
  cancelResolve()
  selected.value = option
  emit('selection', option)
  emit('update:modelValue', option.id)
  toggleOpen(false)
}
function clear(): void {
  if (props.disabled) return
  cancelResolve()
  selected.value = undefined
  emit('selection', undefined)
  keyword.value = ''
  emit('update:modelValue', '')
  resetSearch()
  if (open.value) void load()
}
watch(
  () => props.modelValue,
  (value) => {
    if (!value || selected.value?.id !== value) void resolveSelected(value)
  },
  { immediate: true },
)
watch(
  () => [props.parentKey, props.scopeKey, props.disabled] as const,
  ([parent, scope], [previousParent, previousScope]) => {
    toggleOpen(false)
    if (parent === previousParent && scope === previousScope) return
    void resolveSelected('')
    if (props.modelValue) emit('update:modelValue', '')
  },
)
onScopeDispose(() => {
  ++listSequence
  ++detailSequence
  clearTimeout(debounce)
  listController?.abort()
  detailController?.abort()
})
</script>

<template>
  <div class="everhaven-reference-select">
    <ComboboxRoot
      :model-value="modelValue || undefined"
      :open="open"
      :disabled="disabled"
      :ignore-filter="true"
      :reset-model-value-on-clear="false"
      :open-on-focus="!searchPlaceholder"
      @update:open="toggleOpen"
    >
      <ComboboxAnchor class="everhaven-reference-select__anchor">
        <ComboboxTrigger
          v-if="searchPlaceholder"
          class="everhaven-reference-select__trigger"
          tabindex="0"
          :aria-label="[label, displayValue(modelValue) || placeholder].filter(Boolean).join(' · ')"
        >
          <span>{{ displayValue(modelValue) || placeholder || label }}</span>
          <ChevronDown :size="16" aria-hidden="true" />
        </ComboboxTrigger>
        <ComboboxInput
          v-else
          class="everhaven-reference-select__input"
          :aria-label="label"
          :placeholder="placeholder || label"
          :model-value="open ? keyword : displayValue(modelValue)"
          @input="onInput"
          @compositionend="onInput"
        />
        <button
          v-if="modelValue"
          type="button"
          class="everhaven-reference-select__clear"
          :aria-label="uiText(clearText, 'system.common.clearSelection')"
          :disabled="disabled"
          @click.stop="clear"
        >
          ×
        </button>
      </ComboboxAnchor>
      <ComboboxPortal>
        <ComboboxContent
          class="everhaven-reference-select__content"
          :class="{ 'everhaven-reference-select__content--dropdown': searchPlaceholder }"
          position="popper"
          :side-offset="5"
        >
          <div v-if="searchPlaceholder" class="everhaven-reference-select__search">
            <ComboboxInput
              class="everhaven-reference-select__input"
              :aria-label="searchPlaceholder"
              :placeholder="searchPlaceholder"
              :model-value="keyword"
              @input="onInput"
              @compositionend="onInput"
            />
          </div>
          <p v-if="loading || resolving" role="status">
            {{ uiText(loadingText, 'system.common.loading') }}
          </p>
          <div v-if="error" role="alert" class="everhaven-reference-select__feedback">
            {{ uiText(errorText, 'system.common.loadFailed') }}
            <button type="button" @click="load(failedPage)">
              {{ uiText(retryText, 'system.common.retry') }}
            </button>
          </div>
          <template v-else>
            <p v-if="!loading && !options.length">
              {{ uiText(emptyText, 'system.common.noResults') }}
            </p>
            <ComboboxItem
              v-for="option in options"
              :key="option.id"
              :value="option.id"
              @select.prevent="onSelect(option)"
              class="everhaven-reference-select__item"
            >
              <span>{{ option.name }}</span>
              <small>{{ [option.code, option.detail].filter(Boolean).join(' · ') }}</small>
            </ComboboxItem>
            <ComboboxItem
              v-if="hasMore && !loading"
              :value="more"
              class="everhaven-reference-select__item"
              @select.prevent="load(page + 1)"
            >
              {{ uiText(moreText, 'system.common.loadMore') }}
            </ComboboxItem>
          </template>
        </ComboboxContent>
      </ComboboxPortal>
    </ComboboxRoot>
    <div v-if="resolveError" class="everhaven-reference-select__feedback" role="alert">
      {{ uiText(errorText, 'system.common.loadFailed') }}
      <button type="button" @click="resolveSelected(modelValue)">
        {{ uiText(retryText, 'system.common.retry') }}
      </button>
    </div>
  </div>
</template>
