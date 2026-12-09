<script setup lang="ts">
import { RouterLink, RouterView } from 'vue-router'
import EverHavenLocaleSwitcher from '@/core/i18n/EverHavenLocaleSwitcher.vue'
import { useLocale } from '@/core/i18n/locale'
import EverHavenThemeSwitcher from './EverHavenThemeSwitcher.vue'
import './auth-layout.css'

const { t } = useLocale()
</script>

<template>
  <main class="auth-layout">
    <div class="auth-layout__theme">
      <EverHavenLocaleSwitcher />
      <EverHavenThemeSwitcher />
    </div>
    <section class="auth-layout__context" aria-labelledby="auth-product-title">
      <div class="auth-layout__orbit" aria-hidden="true">
        <span class="auth-layout__orbit-ring auth-layout__orbit-ring--outer"></span>
        <span class="auth-layout__orbit-ring auth-layout__orbit-ring--inner"></span>
        <span class="auth-layout__orbit-core"></span>
      </div>
      <RouterLink :to="{ name: 'system' }" class="auth-layout__brand">
        <span class="auth-layout__brand-mark" aria-hidden="true">E</span>
        <strong>EverHaven WMS</strong>
      </RouterLink>
      <div class="auth-layout__message">
        <h1 id="auth-product-title">{{ t('auth.layout.heroTitle') }}</h1>
        <p>{{ t('auth.layout.heroDescription') }}</p>
      </div>
    </section>
    <section class="auth-layout__content" aria-labelledby="auth-entry-title">
      <RouterView />
    </section>
  </main>
</template>
