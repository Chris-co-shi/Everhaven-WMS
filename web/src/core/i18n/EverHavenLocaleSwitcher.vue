<script setup lang="ts">
import { computed } from 'vue'
import { useLocale } from './locale'

const { locale, supportedLocales, setLocale, t } = useLocale()
const options = computed(() =>
  supportedLocales.value
    .filter((item) => item.enabled)
    .sort((a, b) => a.sortOrder - b.sortOrder || a.localeCode.localeCompare(b.localeCode)),
)
</script>

<template>
  <select
    class="everhaven-ui-select locale-switcher"
    :aria-label="t('locale.mode')"
    :value="locale"
    @change="setLocale(($event.target as HTMLSelectElement).value)"
  >
    <option
      v-for="option in options"
      :key="option.localeCode"
      :value="option.localeCode"
      :lang="option.localeCode"
    >
      {{ option.nativeName }}
    </option>
  </select>
</template>

<style scoped>
.locale-switcher {
  width: auto;
  max-width: 8rem;
}
</style>
