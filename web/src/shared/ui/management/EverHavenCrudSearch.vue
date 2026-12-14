<script setup lang="ts">
import { ref } from 'vue'
import { Search, X } from '@lucide/vue'
import { useLocale } from '@/shared/i18n'
import EverHavenButton from '../EverHavenButton.vue'
import EverHavenInput from '../EverHavenInput.vue'
import './everhaven-management.css'

defineProps<{ label: string; inputmode?: 'numeric'; maxlength?: number }>()
const { t } = useLocale()
const model = defineModel<string>({ required: true })
const container = ref<HTMLElement>()
function clear() {
  model.value = ''
  container.value?.querySelector('input')?.focus()
}
</script>

<template>
  <div ref="container" class="everhaven-crud-search">
    <label class="everhaven-crud-search__field">
      <Search :size="17" aria-hidden="true" />
      <span class="sr-only">{{ label }}</span>
      <EverHavenInput
        v-model="model"
        type="search"
        :inputmode="inputmode"
        :maxlength="maxlength"
        :placeholder="label"
      />
    </label>
    <EverHavenButton
      v-if="model"
      type="button"
      variant="ghost"
      size="icon"
      class="everhaven-crud-search__clear"
      :aria-label="t('ux.list.clearQuery')"
      :title="t('ux.list.clearQuery')"
      @click="clear"
    >
      <X :size="16" aria-hidden="true" />
    </EverHavenButton>
  </div>
</template>
