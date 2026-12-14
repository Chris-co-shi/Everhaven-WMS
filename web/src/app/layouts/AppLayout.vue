<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useMediaQuery } from '@vueuse/core'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import {
  DialogClose,
  DialogContent,
  DialogOverlay,
  DialogPortal,
  DialogRoot,
  DialogTitle,
  DialogTrigger,
} from 'reka-ui'
import { useAuthSessionStore } from '@/shared/auth'
import { useLocale } from '@/shared/i18n'
import AppNavigation from './AppNavigation.vue'
import { buildNavigation, canVisitMenuRoute, navigationPath } from './navigation-tree'
import AppAccountMenu from './AppAccountMenu.vue'
import { readNavigationCollapsed, writeNavigationCollapsed } from './navigation-preference'
import { languageNotice } from '../runtime'
import './app-layout.css'

const route = useRoute()
const collapsed = ref(readNavigationCollapsed())
const drawerOpen = ref(false)
const router = useRouter()
const session = useAuthSessionStore()
const { t } = useLocale()
const narrow = useMediaQuery('(max-width: 69.999rem)')
const iconOnly = computed(() => collapsed.value || narrow.value)
const navigation = computed(() =>
  buildNavigation(session.context?.menus ?? [], (name) =>
    canVisitMenuRoute(router, name, session.can),
  ),
)
const ancestors = computed(() => navigationPath(navigation.value, route.name).slice(0, -1))

function revealNavigation() {
  if (narrow.value) drawerOpen.value = true
  else collapsed.value = false
}

watch(collapsed, writeNavigationCollapsed)
watch(
  () => route.fullPath,
  () => {
    drawerOpen.value = false
  },
)
</script>

<template>
  <div class="app-shell" :class="{ 'app-shell--collapsed': collapsed }">
    <a class="skip-link" href="#workspace">{{ t('navigation.skip') }}</a>
    <aside class="app-sidebar" :aria-label="t('navigation.sidebar')">
      <RouterLink :to="{ name: 'home' }" class="app-brand" aria-label="EverHaven WMS">
        <span class="app-brand__mark" aria-hidden="true">E</span>
        <strong class="app-brand__copy">EverHaven WMS</strong>
      </RouterLink>

      <nav id="main-navigation" class="app-sidebar__navigation" :aria-label="t('navigation.main')">
        <AppNavigation :nodes="navigation" :icon-only="iconOnly" @reveal="revealNavigation" />
      </nav>

      <div class="app-sidebar__footer">
        <button
          type="button"
          class="app-sidebar__toggle"
          :aria-label="t(collapsed ? 'navigation.expand' : 'navigation.collapse')"
          :title="t(collapsed ? 'navigation.expand' : 'navigation.collapse')"
          :aria-expanded="!collapsed"
          aria-controls="main-navigation"
          @click="collapsed = !collapsed"
        >
          <span class="app-panel-icon" aria-hidden="true"></span>
          <span class="app-sidebar__toggle-label">{{
            t(collapsed ? 'navigation.expand' : 'navigation.collapse')
          }}</span>
        </button>
      </div>
    </aside>

    <div class="app-workspace">
      <header class="app-header">
        <div class="app-header__leading">
          <DialogRoot v-model:open="drawerOpen">
            <DialogTrigger
              class="app-icon-button app-mobile-trigger"
              :aria-label="t('navigation.open')"
            >
              <span class="app-panel-icon" aria-hidden="true"></span>
            </DialogTrigger>
            <DialogPortal>
              <DialogOverlay class="app-drawer-overlay" />
              <DialogContent class="app-drawer" :aria-describedby="undefined">
                <div class="app-drawer__header">
                  <DialogTitle>{{ t('navigation.main') }}</DialogTitle>
                  <DialogClose class="app-icon-button" :aria-label="t('navigation.close')"
                    >×</DialogClose
                  >
                </div>
                <nav :aria-label="t('navigation.main')">
                  <AppNavigation :nodes="navigation" @navigate="drawerOpen = false" />
                </nav>
              </DialogContent>
            </DialogPortal>
          </DialogRoot>
          <div
            v-if="ancestors.length"
            class="app-header__location"
            :aria-label="t('navigation.location')"
          >
            <span v-for="ancestor in ancestors" :key="ancestor.id">{{
              t(ancestor.messageKey)
            }}</span>
          </div>
          <strong v-else class="app-header__brand">EverHaven WMS</strong>
        </div>
        <AppAccountMenu v-if="session.context" :display-name="session.context.displayName" />
      </header>

      <main id="workspace" class="app-content" tabindex="-1">
        <p v-if="languageNotice" role="status" class="mb-3 rounded border bg-card p-3">
          {{ t('system.locale.' + languageNotice) }}
        </p>
        <RouterView :key="String(route.name)" />
      </main>
    </div>
  </div>
</template>
