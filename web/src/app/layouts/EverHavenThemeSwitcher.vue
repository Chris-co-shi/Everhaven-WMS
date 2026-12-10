<script setup lang="ts">
import { RadioGroupItem, RadioGroupRoot } from 'reka-ui'
import { useLocale } from '@/shared/i18n'
import { setTemporaryTheme, useTheme, type ThemePreference } from '@/shared/styles'

const props = defineProps<{ temporary?: boolean }>()
const { t } = useLocale()
const { preference, setPreference } = useTheme()
const options: ReadonlyArray<{ value: ThemePreference; label: string }> = [
  { value: 'light', label: 'theme.light' },
  { value: 'dark', label: 'theme.dark' },
  { value: 'system', label: 'theme.system' },
]
function change(value: unknown) {
  if (value !== 'light' && value !== 'dark' && value !== 'system') return
  if (props.temporary) setTemporaryTheme(value)
  else setPreference(value)
}
</script>

<template>
  <RadioGroupRoot
    class="theme-switcher"
    :aria-label="t('theme.mode')"
    orientation="horizontal"
    :model-value="preference"
    @update:model-value="change"
  >
    <RadioGroupItem
      v-for="option in options"
      :key="option.value"
      :value="option.value"
      class="theme-switcher__option"
    >
      {{ t(option.label) }}
    </RadioGroupItem>
  </RadioGroupRoot>
</template>

<style scoped>
.theme-switcher {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  padding: 2px;
  border: 1px solid var(--everhaven-color-border);
  border-radius: var(--everhaven-radius-round);
  background: color-mix(in srgb, var(--everhaven-color-bg-subtle) 72%, transparent);
}

.theme-switcher__option {
  min-width: 42px;
  height: var(--everhaven-control-height-compact);
  padding: 0 var(--everhaven-space-2);
  border: 0;
  border-radius: var(--everhaven-radius-round);
  color: var(--everhaven-color-text-muted);
  background: transparent;
  font-size: var(--everhaven-font-size-xs);
  line-height: 1;
  cursor: pointer;
  transition:
    color var(--everhaven-motion-fast),
    background-color var(--everhaven-motion-fast),
    box-shadow var(--everhaven-motion-fast);
}

.theme-switcher__option:hover {
  color: var(--everhaven-color-text-primary);
}

.theme-switcher__option[aria-checked='true'] {
  color: var(--everhaven-color-brand);
  background: var(--everhaven-color-bg-surface);
  box-shadow: var(--everhaven-shadow-surface);
  font-weight: 600;
}

@media (prefers-reduced-motion: reduce) {
  .theme-switcher__option {
    transition: none;
  }
}
</style>
