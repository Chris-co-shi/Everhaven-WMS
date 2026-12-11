<script setup lang="ts">
import { useLocale } from './locale'

const { locale, supportedLocales, setLocale, t } = useLocale()
async function change(event: Event) {
  if (!(event.target instanceof HTMLSelectElement)) return
  await setLocale(event.target.value)
  event.target.value = locale.value
}
</script>

<template>
  <select
    class="everhaven-ui-select locale-switcher"
    :aria-label="t('locale.mode')"
    :value="locale"
    @change="change"
  >
    <option
      v-for="option in supportedLocales"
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
  max-width: 14rem;
}
</style>
