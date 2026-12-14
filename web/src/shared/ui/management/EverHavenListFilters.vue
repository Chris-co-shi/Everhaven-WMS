<script setup lang="ts">
import { ref, useId } from 'vue'
import { useLocale } from '@/shared/i18n'
import EverHavenButton from '../EverHavenButton.vue'
import './everhaven-management.css'

defineProps<{ changed: boolean; additionalCount?: number }>()
defineEmits<{ reset: [] }>()
const { t } = useLocale()
const expanded = ref(false)
const panelId = useId()
</script>

<template>
  <div class="everhaven-list-filters">
    <slot />
    <EverHavenButton
      v-if="$slots.more"
      type="button"
      variant="outline"
      :aria-expanded="expanded"
      :aria-controls="panelId"
      @click="expanded = !expanded"
    >
      {{
        additionalCount
          ? t('ux.list.morefilterscount', [additionalCount])
          : t('ux.list.morefilters')
      }}
    </EverHavenButton>
    <EverHavenButton v-if="changed" type="button" variant="ghost" @click="$emit('reset')">
      {{ t('ux.list.resetfilters') }}
    </EverHavenButton>
    <slot name="actions" />
    <div v-if="$slots.more" v-show="expanded" :id="panelId" class="everhaven-list-filters__more">
      <slot name="more" />
    </div>
  </div>
</template>
